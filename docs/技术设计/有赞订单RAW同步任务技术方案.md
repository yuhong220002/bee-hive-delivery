# 有赞订单RAW同步任务技术方案

## 1. 目标与需求对齐

- 对应需求文档：
  - `docs/外部需求文档/小翊助手产品需求.md`
  - `docs/需求设计/用户资产系统需求文档.md`
- 对应上位技术文档：
  - `docs/技术设计/server多源数据接入与资产融合架构说明.md`
- 对应有赞接口文档：
  - `docs/youzan/交易接口/查询订单列表（时间范围或增量）.md`
- 目标摘要：在 `apps/server` 现有 scheduler 体系内落地“有赞订单 -> RAW”任务，面向“从 2020 年开始全量回灌全部历史订单”的场景，先按月份发现有数据的月份，再把有数据的月份按每 100 条展开为执行 chunk；每个 chunk 先调用订单列表接口拿到该页 `tid`，再逐单调用订单详情接口，把详情 JSON 写入 `xy_raw_youzan_order`，并支持失败 chunk 重跑与分页上限保护。
- 非目标摘要：
  - 不在本任务中完成 RAW -> `xy_customer_order` 的订单融合；
  - 不在本任务中建设 Webhook 实时订单同步；
  - 不在本任务中改造 scheduler 为运行中动态追加 chunk；
  - 不在本任务中设计前端页面或运营后台。

## 2. 现状与复用点

- 现有模块/服务：
  - `com.xiaoyi.youzan`：已有 `YouzanCredential`、`YouzanManualSyncGateway`、`YouzanRawSyncService`；
  - `com.xiaoyi.integration.staging`：已有 `xy_raw_youzan_order` 实体 `RawYouzanOrder`；
  - `com.xiaoyi.scheduler`：已具备 `plan() + executeChunk()` 的任务执行模型。
- 已有订单 RAW 能力：
  - `YouzanRawSyncService.syncOrders(configId)` 已能把订单 payload Upsert 写入 `xy_raw_youzan_order`；
  - `RawYouzanOrder` 已定义 `(tenant_id, source_config_id, tid)` 唯一约束，适合重复回放覆盖。
- 当前不足：
  - `YouzanManualSyncGateway.fetchOrders(credential)` 没有显式暴露时间窗、页码、页大小、增量水位等控制参数；
  - 当前能力更适合人工触发或小范围探测，不适合历史大盘回灌；
  - 尚未把“时间窗切片 + 深度分页保护 + 增量 overlap”建模为标准调度任务。

## 3. 方案总览

- 一句话方案：新增一个“有赞订单 RAW 同步”调度任务，`plan()` 先从 2020-01 起按自然月探测有数据的月份，并把这些月份按每页 100 条展开为静态 page chunks；`executeChunk()` 先按“月份 + pageNo + pageSize=100”调用 `youzan.trades.sold.get` 拉到该页订单号，再对该页每个 `tid` 调用 `youzan.trade.get/4.0.0`，最后把订单详情 Upsert 到 `xy_raw_youzan_order`。
- 影响面：
  - scheduler：新增 `YouzanOrderRawSyncTaskHandler` 与配套参数 DTO；
  - youzan：扩展网关/服务以支持按 `start_created/end_created`、`start_update/end_update`、`page_no/page_size` 拉单；
  - staging：继续复用 `xy_raw_youzan_order`，不新增 discovery 中间表；
  - docs：新增本技术文档与后续执行记录。
- 关键取舍：
  - 采用“两阶段静态分片”：先按月发现，再把有数据月份展开为 page chunks；
  - 全量回灌主链路按 `created` 月份切分，而不是按天切分；
  - 单个执行 chunk 固定承载 1 页（100 条），方便失败精确重跑；
  - 若某个月超过 100 页，则该月继续下钻到日级规划，避免撞上有赞页码上限。

## 4. 详细设计

### 4.1 模块/服务边界

- `com.xiaoyi.scheduler`
  - 新增 `YouzanOrderRawSyncTaskHandler`
  - 负责 `taskCode` 注册、默认 cron、默认参数、`plan()`、`executeChunk()`
- `com.xiaoyi.youzan`
  - 扩展 `YouzanManualSyncGateway`
    - 新增按月份/时间窗与分页获取订单列表的能力；
    - 新增按 `tid` 获取订单详情的能力；
  - 扩展 `YouzanRawSyncService`
    - 新增“按窗口同步订单”的方法，复用现有 `RawYouzanOrder` Upsert 逻辑；
  - 可新增 `YouzanOrderWindowSyncService`（如需）
    - 负责月份探测、页数规划、单页执行、详情回填、深度分页保护。
- `com.xiaoyi.integration.staging`
  - 继续复用 `RawYouzanOrder`
  - 不新增 planning 中间表，不持久化“窗口规划明细表”。

### 4.2 数据模型与迁移

#### 唯一方案：不新增 RAW 表，不建 planning 中间表

- 落库目标固定为 `xy_raw_youzan_order`；
- 继续复用以下字段：
  - `tid`：订单唯一标识；
  - `yz_open_id`：买家标识；
  - `source_updated_at`：来源更新时间；
  - `payload_json`：完整订单原始 JSON；
  - `sync_status` / `error_message`：拉取状态。
- `plan()` 只生成静态 chunk 参数，不写中间表。

示例 chunk 参数：

```json
{
  "configId": "01HYZCFG...",
  "syncMode": "BACKFILL_CREATED",
  "periodType": "MONTH",
  "windowStart": "2026-03-01 00:00:00",
  "windowEnd": "2026-03-31 23:59:59",
  "pageNo": 7,
  "pageSize": 100,
  "pageLimit": 100,
  "monthRecordCount": 683,
  "monthPageCount": 7
}
```

#### 迁移步骤

1. 不新增 RAW 建表脚本；
2. 不修改 `xy_raw_youzan_order` 现有表结构；
3. scheduler 仅新增任务配置与 handler；
4. 若现有订单同步入口只支持全量抓取，需扩展网关契约但保持旧入口兼容。

#### 兼容策略

- 现有 `YouzanRawSyncService.syncOrders(configId)` 可继续保留为人工探测/小范围同步入口；
- 正式的全量回灌统一走 scheduler handler；
- 两条入口最终都写入同一张 RAW 表，依赖唯一键 Upsert 保证结果收敛。

### 4.3 API 契约

| API | 方法 | 路径 | 说明 |
| --- | --- | --- | --- |
| 查询任务配置 | GET | `/api/v1/scheduler/tasks` | 查看任务配置 |
| 手动触发任务 | POST | `/api/v1/scheduler/tasks/{taskCode}/trigger` | 创建 run 并执行 planning |
| 查询任务 runs | GET | `/api/v1/scheduler/tasks/{taskCode}/runs` | 查询任务实例 |
| 查询某个 run 的 chunks | GET | `/api/v1/scheduler/runs/{runId}/chunks` | 查看时间窗分片执行情况 |
| 停止 run | POST | `/api/v1/scheduler/runs/{runId}/stop` | 请求停止运行 |
| 重跑失败 chunk | POST | `/api/v1/scheduler/runs/{runId}/rerun-failed` | 仅重跑失败窗口 |

任务默认参数 JSON 建议：

```json
{
  "configId": "01HYZCFG...",
  "syncMode": "BACKFILL_CREATED",
  "startMonth": "2020-01",
  "endMonth": "2026-03",
  "pageProbeSize": 100,
  "pageSize": 100,
  "pageLimit": 100,
  "enableDayFallbackWhenMonthOverLimit": true,
  "maxChunkConcurrency": 1
}
```

参数说明：

- `syncMode`
-  - `BACKFILL_CREATED`：按创建时间做全量历史回灌；
- `startMonth` / `endMonth`
  - 全量回灌的月份闭区间，默认从 `2020-01` 开始；
- `pageProbeSize`
  - 月份探测与执行统一按 100 条分页；
- `pageSize`
  - 使用接口上限 100；
- `pageLimit`
  - 固定 100，对齐有赞页码上限；
- `enableDayFallbackWhenMonthOverLimit`
  - 若某个月实际页数超过 100，则自动下钻到该月内按天重新规划；
- `maxChunkConcurrency`
  - 默认 1，先保证稳定，再看限流情况调高。

### 4.4 Chunk 拆分方案（核心）

#### 4.4.1 拆分原则

- chunk 的最小执行单元是“某个月份中的某一页 100 条”，不是整个月，也不是单个订单；
- `plan()` 阶段先判断月份是否有数据，再把有数据月份展开为 page chunks；
- `executeChunk()` 每次只处理 1 个 `pageNo`；
- chunk 内固定顺序为“列表 1 次 + 详情 N 次（N<=100）”；
- 如果月份页数超过 `pageLimit`，则该月不直接执行，而是回退为“按天探测 + 按页切 chunk”。

#### 4.4.2 推荐拆分层级

**Chunk A：月份探测 chunk（plan 阶段内部动作，不作为最终执行单元）**

- 场景：首次建 RAW、补 2020 年以来的历史订单；
- 探测范围：从 `2020-01` 起按自然月遍历到当前月；
- 探测方式：每月先请求第一页，读取该月总量/分页信息；
- 结果处理：
  - 月份无数据：不生成执行 chunk；
  - 月份有数据且总页数 `<= 100`：展开为 page chunks；
  - 月份有数据但总页数 `> 100`：该月转入按天规划。

**Chunk B：月份执行 chunk（最终执行单元）**

- 场景：某个月已确认有数据，且总页数在安全上限内；
- 切分方式：该月每 100 条一页，每页 1 个 chunk；
- 执行方式：先取该页列表，再对页内每个 `tid` 逐单拉详情；
- 示例：2023-11 月共有 683 条，则生成 7 个 chunk：`pageNo=1..7`；
- 好处：
  - 单个 chunk 足够小，失败重跑精确；
  - 不需要在 chunk 内再翻多页，执行结果更稳定；
  - scheduler 层能直接看到“某月第几页”失败。

**Chunk C：月份超限 fallback（日级再展开）**

- 场景：某个月总页数超过 100 页；
- 处理方式：该月不直接按月执行，而是在 `plan()` 阶段按天重算；
- 日级规则：
  - 先按天探测；
  - 有数据的日子再按 100 条一页切 chunk；
- 目的：解决单月超过 1 万条时无法完整分页的问题。

**Chunk D：异常补偿**

- 场景：某次 run 中部分 chunk 失败、接口限流、代理异常；
- 处理方式：直接走 `rerun-failed`；
- 不单独设计“失败订单清单表”，只重跑失败 page chunk；
- 若失败原因为月份超限，则重新触发带 fallback 的新 run。

#### 4.4.3 为什么这样拆

- 你们当前目标是一次性把历史全量拉齐，先按月比按天更接近真实业务批次，也更容易管理 2020 年以来的大时间跨度；
- 月份先探测、再只对“有数据月份”生成执行 chunk，可以避免大量空月份空跑；
- 100 条一页直接对应 1 个执行 chunk，失败重跑最小化，不需要重复扫整个月；
- 用列表接口做“发现”，用详情接口做“落 RAW”，既保留 chunk 粒度稳定性，也能保证 RAW 里存的是完整订单详情；
- 但有赞仍有 `page_no <= 100` 的硬上限，所以必须保留“月超限 -> 日级 fallback”这个保护条件。

### 4.5 执行流程

#### 4.5.1 plan()

1. 读取 `configId`、`startMonth`、`endMonth`；
2. 从 `2020-01` 起按月遍历目标月份区间；
3. 对每个月先请求第一页，判断是否有数据、总记录数、总页数；
4. 若该月无数据，则跳过；
5. 若该月页数 `<= 100`，则按 `pageNo=1..N` 生成 `PlannedChunk`；
6. 若该月页数 `> 100`，则对该月按天重复 3~5 的规划逻辑；
7. 写入 run 统计：扫描月份数、有数据月份数、生成的 page chunk 数。

#### 4.5.2 executeChunk()

1. 读取 chunk 中的 `windowStart/windowEnd/pageNo/pageSize`；
2. 使用 `youzan.trades.sold.get` 拉取该月份（或 fallback 日）的指定页，得到该页订单号列表；
3. 对该页中的每个 `tid` 调用 `youzan.trade.get/4.0.0` 获取详情；
4. 把详情映射为 `RawYouzanOrder` Upsert：
   - `tid` <- 订单号；
   - `yz_open_id` <- 买家标识；
   - `source_updated_at` <- 订单更新时间；
   - `payload_json` <- 单笔订单详情 JSON；
5. 统计 `writtenCount / successCount / failedCount`；
6. 当前页执行完成即结束，不在 chunk 内继续翻下一页。

### 4.6 安全/权限/审计

- 鉴权方式：复用 scheduler 当前管理入口，仅 `system` 租户允许创建/修改/触发任务；
- 权限校验点：
  - `configId` 必须属于当前租户；
  - `taskCode`、`runId` 查询与控制必须按租户过滤；
- 审计记录：
  - scheduler 自带 `xy_scheduled_task_run` / `xy_scheduled_task_chunk`；
  - 订单 RAW Upsert 结果体现在 `xy_raw_youzan_order.updated_time/source_updated_at`；
- 日志中禁止直接打印完整订单 payload，仅允许输出 `tid`、时间窗、计数与错误摘要。

### 4.7 可靠性（幂等/重试/降级）

- 幂等策略：
  - `xy_raw_youzan_order` 以 `(tenant_id, source_config_id, tid)` Upsert；
  - 同一月份同一页重复执行不会产生脏重复。
- 重试策略：
  - page chunk 失败后依赖 scheduler `rerun-failed`；
  - chunk 内部不做无限重试；
  - 对 4101 限流类错误可做有限退避（如 1~2 次），仍失败则把 chunk 标记 FAILED。
- 降级/兜底：
  - 某个 page chunk 失败只影响该页，不阻塞其他页；
  - 发现月份超出页码上限时转入日级 fallback，避免误以为“任务成功但实际漏单”。

### 4.8 可观测性（日志/指标）

- `plan()` 日志：
  - `configId`、扫描月份区间、扫描月份数、有数据月份数、生成 chunk 数；
- `executeChunk()` 日志：
  - `runId`、`chunkNo`、`windowStart`、`windowEnd`、`pageNo`、拉取条数、写入条数、失败条数、耗时；
- 关键指标：
  - `plannedMonthCount`
  - `activeMonthCount`
  - `plannedPageChunkCount`
  - `successOrderCount`
  - `failedOrderCount`
  - `monthOverLimitFallbackCount`
  - `rateLimitFailureCount`
- 告警：
  - 单个 chunk 连续限流失败；
  - 单个月份命中深度分页上限；
  - `RUNNING` run 长时间无心跳。

## 5. 上线策略

- 灰度/开关：
  - 初始仅对 `system` 租户、单个 `configId` 启用；
  - 先只开放手动 trigger，不直接开 cron；
  - 首轮先从 `2020-01` 起扫描到当前月，但只执行少量月份做抽样验证，确认页级 chunk 正常后再放开全量。
- 回滚：
  - 停止任务配置并停止当前 run；
  - `xy_raw_youzan_order` 保留已写数据，不自动删除；
  - 若窗口策略不合理，修正文档/代码后重跑失败 chunk 或新建 run。

## 6. 任务拆解(含依赖/并行)

- [✓] 任务 1：新增 `youzan_raw_order_sync` 的 `ScheduledTaskHandler` 骨架（依赖：无；产出：可注册 taskCode、默认参数、默认 cron）。
- [✓] 任务 2：扩展 `YouzanManualSyncGateway` 支持按月份/日期区间 + `pageNo/pageSize` 拉取订单（依赖：任务 1；验收：可传 `start/end + pageNo/pageSize`）。
- [✓] 任务 3：扩展 `YouzanRawSyncService` 的单页订单同步方法（依赖：任务 2；验收：单页 100 条先拉列表、再逐单拉详情并 Upsert 到 `xy_raw_youzan_order`）。
- [✓] 任务 4：实现 handler 的 `plan()`（依赖：任务 1；与任务 2 可并行；验收：从 `2020-01` 起按月扫描，只为有数据月份生成 page chunks，并在必要时转日级 fallback）。
- [✓] 任务 5：实现 handler 的 `executeChunk()`（依赖：任务 3、任务 4；验收：每个 chunk 只拉一个 page，并对该页订单逐单拉详情后输出统计）。
- [✓] 任务 6：补全“空月份跳过、单月多页、单月超 100 页 fallback、day fallback 再超限、重复回放幂等边界”测试（依赖：任务 5；验收：异常路径可稳定断言）。
- [✓] 任务 7：本地手动验证 run/chunk 与 RAW 行写入（依赖：任务 5、任务 6；验收：至少完成一次月份扫描 + 页级 chunk 真实调试）。
- [blocked] 任务 8：完成从 2020 年开始的全量回灌执行基线记录（依赖：任务 7；验收：明确月级扫描效率、页级 chunk 吞吐与 fallback 月份分布）。

## 7. 测试策略与用例

- 最小测试集：
  - `plan()` 能按月份生成 page chunks；
- `executeChunk()` 能执行单页列表探测 + 逐单详情写入 RAW；
  - `rerun-failed` 能仅重跑失败页。
- 关键边界用例：
  - 某个月无订单；
  - 某个月有 1 页数据；
  - 某个月有多页数据但未触顶；
  - 某个月超过 `pageLimit` 后进入日级 fallback；
  - `pageProbeSize != pageSize` 时仍按实际执行页大小生成 chunk；
  - 日级 fallback 后单天仍超过 `pageLimit` 时明确失败；
- 相同 `tid` 状态更新后 `source_updated_at/payload_json` 被详情接口最新返回覆盖。
- 验证步骤：
  - `cd apps/server && ./gradlew test`
  - 手动 trigger scheduler task，查看 run/chunk 与 `xy_raw_youzan_order` 数据。

## 8. 风险与未决项

- [RISK] 有赞订单接口存在分页深度上限，若某个月订单量超过 1 万条，必须依赖 fallback 继续下钻，否则月级规划会漏单。
- [RISK] 4101 不一定只表示单纯频率过高，也可能与账号权限或欠费有关，不能把它简单当成“重试即可恢复”。
- [RISK] 每个 100 条 chunk 会额外放大为最多 100 次详情调用，详情接口频率限制会比单纯列表方案更敏感。
- [RISK] 从 2020 年开始按月扫描会带来较长 planning 时间，若按月第一页探测都走真实接口，需要评估 planning 阶段耗时。
- [OPEN] 是否把“月份探测第一页”直接复用为 `pageNo=1` 的执行结果，以减少重复请求，当前文档先按实现简单性分开处理。
- [OPEN] 当前主链路已经接入 `youzan.trade.get` 作为详情回填接口；后续若需要进一步降频，可评估是否对详情调用增加限流/退避策略。

## 9. 执行记录

| 日期 | 任务/变更 | 测试/验证 | 遗留/风险 |
| --- | --- | --- | --- |
| 2026-03-26 | 初版文档：确定“时间窗 chunk + chunk 内分页 + overlap 增量”的有赞订单 RAW 同步方案 | 文档自检 | 待代码落地与真实店铺窗口调优 |
| 2026-03-26 | 按最新共识修正文档：全量回灌改为“从 2020 年起按月扫描，只对有数据月份按 100 条/页展开 chunk”，并补充月超限 fallback | 文档自检 | 待验证按月 planning 耗时与超限月份占比 |
| 2026-03-26 | [TASK-1-START] 开始执行任务 1：新增 `youzan_raw_order_sync` 任务接入现有 task_config/task_run/task_chunk 任务系统 | 待任务完成后统一补充 | 无 |
| 2026-03-26 | [TASK-1-DONE] 新增 `YouzanOrderRawSyncTaskHandler`，自动接入 `TaskRegistry -> ScheduledTaskConfigService -> DatabaseTaskScheduler` 现有任务系统链路 | `./gradlew test --tests "com.xiaoyi.scheduler.YouzanOrderRawSyncTaskHandlerTest"` 通过 | 无 |
| 2026-03-26 | [TASK-2-START] 开始执行任务 2：扩展 `YouzanManualSyncGateway` 按时间区间 + pageNo/pageSize 拉取订单 | 待任务完成后统一补充 | 无 |
| 2026-03-26 | [TASK-2-DONE] `YouzanManualSyncGateway` 新增 `fetchOrdersByCreated(...)`，`DefaultYouzanManualSyncGateway` 已支持按任意创建时间区间探测/拉取单页订单 | `./gradlew test --tests "com.xiaoyi.youzan.YouzanRawSyncServiceTest"` 通过 | 无 |
| 2026-03-26 | [TASK-3-START] 开始执行任务 3：扩展单页订单 RAW Upsert 服务 | 待任务完成后统一补充 | 无 |
| 2026-03-26 | [TASK-3-DONE] `YouzanRawSyncService` 新增 `probeOrdersByCreated(...)` 与 `syncOrdersByCreatedPage(...)`，复用现有 `RawYouzanOrder` 唯一键 Upsert | `./gradlew test --tests "com.xiaoyi.youzan.YouzanRawSyncServiceTest"` 通过 | 无 |
| 2026-03-26 | [TASK-4-START] 开始执行任务 4：实现按月扫描 + 日级 fallback 的 `plan()` | 待任务完成后统一补充 | 无 |
| 2026-03-26 | [TASK-4-DONE] `plan()` 已支持从 `2020-01` 起按月探测，只为有数据月份生成页级 chunk，并在月页数超限时转日级 fallback | `./gradlew test --tests "com.xiaoyi.scheduler.YouzanOrderRawSyncTaskHandlerTest"` 通过 | 无 |
| 2026-03-26 | [TASK-5-START] 开始执行任务 5：实现单页 `executeChunk()` 与 no-op 空任务兜底 | 待任务完成后统一补充 | 无 |
| 2026-03-26 | [TASK-5-DONE] `executeChunk()` 已按 `windowStart/windowEnd/pageNo/pageSize` 执行单页写 RAW，并对无数据区间生成显式 no-op chunk，避免掉回默认单 chunk 路径误执行 | `./gradlew test --tests "com.xiaoyi.scheduler.YouzanOrderRawSyncTaskHandlerTest"` 通过 | 无 |
| 2026-03-26 | [TASK-6-START] 开始执行任务 6：补齐月份无数据、多页、超限 fallback、单页写入等测试 | 待任务完成后统一补充 | 无 |
| 2026-03-26 | [TASK-6-DONE] 新增 `YouzanOrderRawSyncTaskHandlerTest` 并扩展 `YouzanRawSyncServiceTest`，覆盖空月份跳过、显式 EMPTY chunk、月级多页、`pageProbeSize != pageSize`、月超限 fallback、day fallback 再超限失败、单页执行和 RAW Upsert | `./gradlew test --tests "com.xiaoyi.scheduler.YouzanOrderRawSyncTaskHandlerTest" --tests "com.xiaoyi.youzan.YouzanRawSyncServiceTest"`、`./gradlew test` 通过 | 无 |
| 2026-03-26 | 按最新执行要求修正订单 RAW 语义：保留每 100 条一个 chunk，但 chunk 内改为先拉列表、再逐单调用 `youzan.trade.get/4.0.0` 写详情到 RAW | 待本轮代码验证补充 | 详情接口频率需关注 |
| 2026-03-26 | [TASK-7-DONE] 使用 `configId=41f6a1e90710d7580caaef9c03` 对 `2026-03` 窗口执行真实联调；run `01KMKE1V1GKW5WHDB59QNHD0WG` 共规划 5 个 chunk、成功处理 427 条，日志确认 chunk 内已逐单调用 `youzan.trade.get/4.0.0` 写详情 RAW | `./gradlew test` 通过；本地服务启动后触发 `/api/v1/scheduler/tasks/youzan_raw_order_sync/trigger`，run 最终 `SUCCESS`，`successChunkCount=5`，`successRecordCount=427` | 已验证详情 fan-out 真实可跑，后续仍需关注详情接口频率 |
| 2026-03-26 | [TASK-8-BLOCKED] 依赖任务 7 的 live 验证结果，当前无法产出真实全量回灌基线 | 未执行 live 基线 | 需在任务 7 完成后记录 planning 耗时、chunk 吞吐与 fallback 分布 |

## 10. 版本记录

| 版本 | 日期 | 修改人 | 修改内容 |
| --- | --- | --- | --- |
| v1.4 | 2026-03-26 | OpenCode | 完成“列表分页 + 逐单详情回填 RAW”的真实联调验证，并关闭任务 7 阻塞 |
| v1.3 | 2026-03-26 | OpenCode | 调整订单 RAW 执行语义为“每页列表发现 + 逐单详情回填 RAW”，保留页级 chunk 方案 |
| v1.2 | 2026-03-26 | OpenCode | 完成任务 1-6 的代码落地与测试验证，并记录任务 7-8 的 live 联调阻塞原因 |
| v1.1 | 2026-03-26 | OpenCode | 按最新全量回灌策略修正为“2020 起按月扫描 + 有数据月份按 100 条/页切 chunk”，并新增月超限 fallback 设计 |
| v1.0 | 2026-03-26 | OpenCode | 新增有赞订单 RAW 同步任务技术方案，明确 chunk 拆分、增量 overlap、分页上限与执行任务拆解 |
