# 有赞用户RAW全量同步任务技术方案

## 1. 目标与需求对齐

- 对应需求文档：
  - `docs/外部需求文档/小翊助手产品需求.md`
  - `docs/需求设计/用户资产系统需求文档.md`
- 对应上位技术文档：
  - `docs/技术设计/server多源数据接入与资产融合架构说明.md`
- 对应有赞接口文档：
  - `docs/youzan/客户接口/查询客户列表.md`
  - `docs/youzan/客户接口/查询客户详情.md`
- 目标摘要：在 `apps/server` 现有 scheduler 体系内落地“有赞用户 -> RAW”任务，面向“从 2020 年开始全量拉取所有有赞客户完整信息”的场景，按时间窗口探测有数据区间，再将有数据区间按约 100 个客户展开为执行 chunk；每个 chunk 先调用 `youzan.scrm.customer.list/1.0.0` 获取客户列表，再逐个调用 `youzan.scrm.customer.detail.get/1.0.1`，将详情 JSON 写入 `xy_raw_youzan_customer`。
- 非目标摘要：
  - 不在本任务中完成 RAW -> 融合用户主档；
  - 不在本任务中把 `external_userid` 补齐进所有客户；
  - 不在本任务中完成 tags/权益卡以外的额外二次 enrichment；
  - 不在本任务中设计前端页面或运营后台。

## 2. 现状与复用点

- 现有模块/服务：
  - `com.xiaoyi.youzan`：已有 `YouzanCredential`、`YouzanManualSyncGateway`、`YouzanRawSyncService`；
  - `com.xiaoyi.integration.staging`：已有 `xy_raw_youzan_customer` 实体 `RawYouzanCustomer`；
  - `com.xiaoyi.scheduler`：已具备 `plan() + executeChunk()` 的任务执行模型。
- 已有用户 RAW 能力：
  - `YouzanRawSyncService.syncCustomers(configId)` 已能通过 `youzan.scrm.customer.list` 拉取全部分页并 Upsert 到 `xy_raw_youzan_customer`；
  - `RawYouzanCustomer` 已定义 `(tenant_id, source_config_id, yz_open_id)` 唯一约束，适合重复回放覆盖；
  - `YouzanRawSyncService.syncExternalUserid(configId, rawRecordIds)` 已支持后置补齐 `external_userid`。
- 当前不足：
  - `syncCustomers(configId)` 是一次性全量跑完，不适合接入 scheduler 做长时间回灌；
  - 当前客户列表拉取没有显式建模 `created_at_*` 时间切片、页码 chunk 与大盘重跑策略；
  - 客户详情接口虽已验证“手机号查询”路径，但尚未验证可稳定用于“全量客户详情扇出”，不宜作为本次主链路依赖。

## 3. 方案总览

- 一句话方案：新增一个“有赞用户 RAW 全量同步”调度任务，`plan()` 按时间窗口探测有数据区间，并把这些区间展开为约 100 人一组的 page chunks；`executeChunk()` 先调用 `youzan.scrm.customer.list/1.0.0` 发现该 chunk 的客户，再逐个调用 `youzan.scrm.customer.detail.get/1.0.1`，优先使用 `yz_open_id + account_type=5`、失败时回退到 `mobile + account_type=2`，最后将详情 Upsert 到 `xy_raw_youzan_customer`。
- 影响面：
  - scheduler：新增 `YouzanCustomerRawSyncTaskHandler` 与配套参数 DTO；
  - youzan：扩展网关/服务以支持按 `created_at_start/created_at_end` + `page_no/page_size` 拉取客户分页；
  - staging：继续复用 `xy_raw_youzan_customer`，不新增 discovery 中间表；
  - docs：新增本技术文档与后续执行记录。
- 关键取舍：
  - 全量主链路用列表接口做“发现”，详情接口做“落 RAW”；
  - 详情查询键值采用“双路径策略”：`yz_open_id/account_type=5` 优先，`mobile/account_type=2` 回退；
  - chunk 固定为“一个时间窗口中的约 100 个客户”，便于失败重跑；
  - 若单个时间窗口超过页码上限，则继续向更小时间粒度下钻。

## 4. 详细设计

### 4.1 模块/服务边界

- `com.xiaoyi.scheduler`
  - 新增 `YouzanCustomerRawSyncTaskHandler`
  - 负责 `taskCode` 注册、默认 cron、默认参数、`plan()`、`executeChunk()`
- `com.xiaoyi.youzan`
  - 扩展 `YouzanManualSyncGateway`
    - 新增按 `created_at_start/created_at_end` 和分页参数获取客户列表的能力；
    - 新增按 `mobile` 获取客户详情的能力；
  - 扩展 `YouzanRawSyncService`
    - 新增“按时间窗口同步单个 100 人 chunk，并逐个拉详情”的方法；
  - 保留 `syncExternalUserid(...)` 作为独立的后置增强链路，不纳入本任务主执行流。
- `com.xiaoyi.integration.staging`
  - 继续复用 `RawYouzanCustomer`
  - 不新增 planning 中间表。

### 4.2 数据模型与迁移

#### 唯一方案：不新增 RAW 表，不建 discovery 中间表

- 落库目标固定为 `xy_raw_youzan_customer`；
- 继续复用以下字段：
  - `yz_open_id`：客户主键；
  - `source_updated_at`：来源更新时间；
  - `payload_json`：客户详情原始 JSON；
  - `external_userid` / `external_userid_status`：后续补齐链路使用；
  - `sync_status` / `error_message`：拉取状态。
- `plan()` 只生成静态 chunk 参数，不写中间表。

示例 chunk 参数：

```json
{
  "configId": "01HYZCFG...",
  "windowType": "MONTH",
  "windowLabel": "2023-08",
  "windowStart": "2023-08-01 00:00:00",
  "windowEnd": "2023-08-31 23:59:59",
  "pageNo": 17,
  "pageSize": 100,
  "totalPages": 19,
  "totalResults": 1875
}
```

#### 迁移步骤

1. 不新增 RAW 建表脚本；
2. 不修改 `xy_raw_youzan_customer` 现有表结构；
3. scheduler 仅新增任务配置与 handler；
4. 若现有客户同步入口只支持一次性全量抓取，需扩展网关契约但保持旧入口兼容。

#### 兼容策略

- 现有 `YouzanRawSyncService.syncCustomers(configId)` 保留为人工探测/一次性导入入口；
- 正式的全量回灌统一走 scheduler handler；
- `syncExternalUserid(...)` 继续保留为后置 enrichment，不与本任务强绑定。

### 4.3 API 契约

| API | 方法 | 路径 | 说明 |
| --- | --- | --- | --- |
| 查询任务配置 | GET | `/api/v1/scheduler/tasks` | 查看任务配置 |
| 手动触发任务 | POST | `/api/v1/scheduler/tasks/{taskCode}/trigger` | 创建 run 并执行 planning |
| 查询任务 runs | GET | `/api/v1/scheduler/tasks/{taskCode}/runs` | 查询任务实例 |
| 查询某个 run 的 chunks | GET | `/api/v1/scheduler/runs/{runId}/chunks` | 查看分片执行情况 |
| 停止 run | POST | `/api/v1/scheduler/runs/{runId}/stop` | 请求停止运行 |
| 重跑失败 chunk | POST | `/api/v1/scheduler/runs/{runId}/rerun-failed` | 仅重跑失败页 |

任务默认参数 JSON 建议：

```json
{
  "configId": "01HYZCFG...",
  "syncMode": "BACKFILL_CREATED",
  "startMonth": "2020-01",
  "endMonth": "2026-03",
  "pageProbeSize": 1,
  "pageSize": 100,
  "pageLimit": 500,
  "enableDayFallbackWhenMonthOverLimit": true,
  "maxChunkConcurrency": 1
}
```

参数说明：

- `syncMode`
  - `BACKFILL_CREATED`：按“成为客户时间”全量回灌；
- `startMonth` / `endMonth`
  - 全量回灌的月份闭区间，默认从 `2020-01` 开始；
- `pageProbeSize`
  - 探测时固定使用 `1`，目的是只拿 `total`，降低 planning 成本；
- `pageSize`
  - 逻辑 chunk 大小为 `100`；底层列表接口单页仍按 `50` 拉取，两页组成一个 chunk；
- `pageLimit`
  - 固定 `500`，对齐当前文档中客户列表接口页码上限；
- `enableDayFallbackWhenMonthOverLimit`
  - 若某个月实际页数超过 `500`，则自动下钻到日级规划；
- `maxChunkConcurrency`
  - 默认 `1`，先保证稳定，再看接口限流情况调高。

### 4.4 Chunk 拆分方案（核心）

#### 4.4.1 拆分原则

- chunk 的最小执行单元是“某个时间窗口中的约 100 个客户”，不是整个月，也不是单个客户；
- `plan()` 阶段先判断月份是否有数据，再把有数据月份展开为 page chunks；
- `executeChunk()` 每次只处理 1 个逻辑 `pageNo`；
- 每个逻辑 page 默认由 2 个底层客户列表页（50 + 50）组成；
- 如果月份页数超过 `pageLimit`，则该月不直接执行，而是回退为“按天探测 + 按页切 chunk”。

#### 4.4.2 推荐拆分层级

**Chunk A：月份探测 chunk（plan 阶段内部动作，不作为最终执行单元）**

- 场景：首次建 RAW、补 2020 年以来的历史客户；
- 探测范围：从 `2020-01` 起按自然月遍历到当前月；
- 探测方式：每月先请求第一页，`page_size=1`，读取该月 `total`；
- 结果处理：
  - 月份无数据：不生成执行 chunk；
  - 月份有数据且总页数 `<= 500`：展开为 page chunks；
  - 月份有数据但总页数 `> 500`：该月转入按天规划。

**Chunk B：月份执行 chunk（最终执行单元）**

- 场景：某个月已确认有数据，且总页数在安全上限内；
- 切分方式：该月每约 100 个客户一组，每组 1 个 chunk；
- 执行方式：先取该组客户列表，再对组内每个客户逐一拉详情；
- 示例：某月共有 1875 个客户，则生成 38 个 chunk：`pageNo=1..38`；
- 好处：
  - 单个 chunk 足够小，失败重跑精确；
  - 不需要在 chunk 内再翻多页，执行结果更稳定；
  - scheduler 层能直接看到“某月第几页”失败。

**Chunk C：月份超限 fallback（日级再展开）**

- 场景：某个月总页数超过 500 页；
- 处理方式：该月不直接按月执行，而是在 `plan()` 阶段按天重算；
- 日级规则：
  - 先按天探测；
  - 有数据的日子再按 50 条一页切 chunk；
- 目的：解决单月客户量过大时无法完整分页的问题。

**Chunk D：异常补偿**

- 场景：某次 run 中部分 chunk 失败、接口限流、网络异常；
- 处理方式：直接走 `rerun-failed`；
- 不单独设计失败客户清单表，只重跑失败 page chunk；
- 若失败原因为窗口过大，则重新触发带 fallback 的新 run。

#### 4.4.3 为什么这样拆

- 你刚刚本地直连 API 验证到客户总量已达 `279737`，直接按页翻会远超单次分页上限；
- `youzan.scrm.customer.list` 会返回 `total`，非常适合“先按时间窗口探测，再展开页级 chunk”；
- 逻辑上按 100 人一个 chunk，比 50 人一个 chunk 更贴近你要求的吞吐粒度；
- 本地验证已经确认 `yz_open_id + account_type=5` 会返回“不存在的帐号类型”，因此主链路必须收敛为手机号详情路径；

### 4.5 执行流程

#### 4.5.1 plan()

1. 读取 `configId`、`startMonth`、`endMonth`；
2. 从 `2020-01` 起按月遍历目标月份区间；
3. 对每个月先请求第一页（`page_size=1`），判断是否有数据、总记录数、总页数；
4. 若该月无数据，则跳过；
5. 若该月页数 `<= 500`，则按 `pageNo=1..N` 生成 `PlannedChunk`；
6. 若该月页数 `> 500`，则对该月按天重复 3~5 的规划逻辑；
7. 写入 run 统计：扫描月份数、有数据月份数、生成的 page chunk 数。

#### 4.5.2 executeChunk()

1. 读取 chunk 中的 `windowStart/windowEnd/pageNo/pageSize`；
2. 使用 `youzan.scrm.customer.list/1.0.0` 拉取该月份（或 fallback 日）的指定逻辑页；
3. 对该逻辑页中的每个客户逐个调用 `youzan.scrm.customer.detail.get/1.0.1`：
   - 优先：`account_id=yz_open_id`, `account_type=5`
   - 回退：`account_id=mobile`, `account_type=2`
4. 把客户详情映射为 `RawYouzanCustomer` Upsert：
   - `yz_open_id` <- 客户主键；
   - `source_updated_at` <- 客户详情中的 `updated_at/created_at`；
   - `payload_json` <- 客户详情原始 JSON；
4. 若记录原来没有 `external_userid_status`，初始化为 `PENDING`；
5. 统计 `writtenCount / successCount / failedCount`；
6. 当前 chunk 执行完成即结束，不在 chunk 内继续翻下一组客户。

### 4.6 安全/权限/审计

- 鉴权方式：复用 scheduler 当前管理入口，仅 `system` 租户允许创建/修改/触发任务；
- 权限校验点：
  - `configId` 必须属于当前租户；
  - `taskCode`、`runId` 查询与控制必须按租户过滤；
- 审计记录：
  - scheduler 自带 `xy_scheduled_task_run` / `xy_scheduled_task_chunk`；
  - 客户 RAW Upsert 结果体现在 `xy_raw_youzan_customer.updated_time/source_updated_at`；
- 日志中禁止直接打印完整客户 payload，仅允许输出 `yz_open_id`、时间窗口、计数与错误摘要。

### 4.7 可靠性（幂等/重试/降级）

- 幂等策略：
  - `xy_raw_youzan_customer` 以 `(tenant_id, source_config_id, yz_open_id)` Upsert；
  - 同一窗口同一页重复执行不会产生脏重复。
- 重试策略：
  - page chunk 失败后依赖 scheduler `rerun-failed`；
  - chunk 内部不做无限重试；
  - 对 4101/网关类错误可做有限退避（如 1~2 次），仍失败则把 chunk 标记 FAILED。
- 降级/兜底：
  - 某个 page chunk 失败只影响该页，不阻塞其他页；
  - 发现窗口超出页码上限时转入日级 fallback，避免误以为“任务成功但实际漏人”。

### 4.8 可观测性（日志/指标）

- `plan()` 日志：
  - `configId`、扫描月份区间、扫描月份数、有数据月份数、生成 chunk 数；
- `executeChunk()` 日志：
  - `runId`、`chunkNo`、`windowStart`、`windowEnd`、`pageNo`、拉取条数、写入条数、失败条数、耗时；
- 关键指标：
  - `plannedMonthCount`
  - `activeMonthCount`
  - `plannedPageChunkCount`
  - `successCustomerCount`
  - `failedCustomerCount`
  - `monthOverLimitFallbackCount`
- 告警：
  - 单个 chunk 连续失败；
  - 单个月份命中页码上限；
  - `RUNNING` run 长时间无心跳。

## 5. 上线策略

- 灰度/开关：
  - 初始仅对 `system` 租户、单个 `configId` 启用；
  - 先只开放手动 trigger，不直接开 cron；
  - 首轮先从最近 1~3 个月窗口做小范围验证，再放开 `2020-01` 全量回灌。
- 回滚：
  - 停止任务配置并停止当前 run；
  - `xy_raw_youzan_customer` 保留已写数据，不自动删除；
  - 若窗口策略不合理，修正文档/代码后重跑失败 chunk 或新建 run。

## 6. 任务拆解(含依赖/并行)

- [✓] 任务 1：新增 `youzan_raw_customer_sync` 的 `ScheduledTaskHandler` 骨架（依赖：无；产出：可注册 taskCode、默认参数、默认 cron）。
- [✓] 任务 2：扩展 `YouzanManualSyncGateway` 支持按 `created_at_start/created_at_end + pageNo/pageSize` 拉取客户列表，并支持单客户详情查询（依赖：任务 1；验收：可传时间窗口与分页参数，且可按 `mobile` 拉详情）。
- [✓] 任务 3：扩展 `YouzanRawSyncService` 的单 chunk 客户同步方法（依赖：任务 2；验收：单 chunk 约 100 个客户先拉列表、再逐个拉详情并 Upsert 到 `xy_raw_youzan_customer`）。
- [✓] 任务 4：实现 handler 的 `plan()`（依赖：任务 1；与任务 2 可并行；验收：从 `2020-01` 起按月扫描，只为有数据月份生成 page chunks，并在必要时转日级 fallback）。
- [✓] 任务 5：实现 handler 的 `executeChunk()`（依赖：任务 3、任务 4；验收：每个 chunk 只拉一个逻辑 page，并对 chunk 内客户逐个拉详情后输出统计）。
- [✓] 任务 6：补全“空月份跳过、月级多页、月超 500 页 fallback、day fallback 再超限、重复回放幂等”测试（依赖：任务 5；验收：异常路径可稳定断言）。
- [✓] 任务 7：本地手动验证 run/chunk 与 RAW 行写入（依赖：任务 5、任务 6；验收：至少完成一次小窗口真实调试）。
- [blocked] 任务 8：完成从 2020 年开始的全量回灌执行基线记录（依赖：任务 7；验收：明确 planning 耗时、chunk 吞吐与 fallback 分布）。

## 7. 测试策略与用例

- 最小测试集：
  - `plan()` 能按月份生成 page chunks；
- `executeChunk()` 能执行“列表发现 + 详情写 RAW”；
  - `rerun-failed` 能仅重跑失败页。
- 关键边界用例：
  - 某个月无客户；
- 某个月有 1 个逻辑 chunk；
- 某个月有多 chunk 数据但未触顶；
  - 某个月超过 `pageLimit` 后进入日级 fallback；
  - `pageProbeSize != pageSize` 时仍按实际执行页大小生成 chunk；
  - 日级 fallback 后单天仍超过 `pageLimit` 时明确失败；
- 无手机号客户会在详情阶段失败并计入失败数；
- 相同 `yz_open_id` 重复执行后 RAW 总量不膨胀。
- 验证步骤：
  - `cd apps/server && ./gradlew test`
  - 手动 trigger scheduler task，查看 run/chunk 与 `xy_raw_youzan_customer` 数据。

## 8. 风险与未决项

- [RISK] 客户列表接口当前文档中虽然给出了 `created_at_*` 时间过滤参数，但这组参数在仓库内尚未做系统级全量验证；本任务实现时必须先补验证，再作为主链路依赖。
- [RISK] 单月客户量若超过 `500 * 50 = 25000`，必须依赖日级 fallback，否则会漏人。
- [RISK] 当前详情主链路完全依赖手机号；无手机号客户无法通过 `customer.detail.get` 拉取详情，会在 chunk 中按单客户失败处理。
- [OPEN] 是否需要在本任务完成后立刻串接 `syncExternalUserid(...)` 形成二阶段链路，当前文档先不纳入主方案。
- [OPEN] `youzan.scrm.customer.search/3.1.0` 是否值得作为后续替代主列表接口，需要在当前 `customer.list` 方案稳定后再评估。

## 9. 执行记录

| 日期 | 任务/变更 | 测试/验证 | 遗留/风险 |
| --- | --- | --- | --- |
| 2026-03-26 | 初版文档：确定“按时间窗口探测 + 页级 chunk 执行”的有赞用户 RAW 全量同步方案 | 文档自检 | 待代码落地与时间过滤参数真实验证 |
| 2026-03-26 | 按最新要求修正文档：逻辑 chunk 调整为约 100 客户/组，列表只做发现，详情接口负责最终 RAW 落库；本地验证确认 `yz_open_id + account_type=5` 不可用，主链路收敛为手机号详情路径 | 待本轮代码验证补充 | 无手机号客户会在详情阶段失败 |
| 2026-03-26 | [TASK-1-START] 开始执行任务 1：新增 `youzan_raw_customer_sync` 任务接入现有 task_config/task_run/task_chunk 任务系统 | 待任务完成后统一补充 | 无 |
| 2026-03-26 | [TASK-1-DONE] 新增 `YouzanCustomerRawSyncTaskHandler`，自动接入现有任务系统链路 | `./gradlew test --tests "com.xiaoyi.scheduler.YouzanCustomerRawSyncTaskHandlerTest"` 通过 | 无 |
| 2026-03-26 | [TASK-2-START] 开始执行任务 2：扩展 `YouzanManualSyncGateway` 按时间区间 + pageNo/pageSize 拉取客户列表 | 待任务完成后统一补充 | 无 |
| 2026-03-26 | [TASK-2-DONE] `YouzanManualSyncGateway` 新增 `fetchCustomersByCreated(...)`，`DefaultYouzanManualSyncGateway` 已支持按 `created_at_start/end` 探测/拉取单页客户列表 | `./gradlew test --tests "com.xiaoyi.youzan.YouzanRawSyncServiceTest"` 通过 | 无 |
| 2026-03-26 | [TASK-3-START] 开始执行任务 3：扩展单页客户 RAW Upsert 服务 | 待任务完成后统一补充 | 无 |
| 2026-03-26 | [TASK-3-DONE] `YouzanRawSyncService` 新增 `probeCustomersByCreated(...)` 与 `syncCustomersByCreatedPage(...)`，复用现有 `RawYouzanCustomer` 唯一键 Upsert | `./gradlew test --tests "com.xiaoyi.youzan.YouzanRawSyncServiceTest"` 通过 | 无 |
| 2026-03-26 | [TASK-4-START] 开始执行任务 4：实现按月扫描 + 日级 fallback 的 `plan()` | 待任务完成后统一补充 | 无 |
| 2026-03-26 | [TASK-4-DONE] `plan()` 已支持从 `2020-01` 起按月探测客户总量，只为有数据月份生成页级 chunk，并在月页数超限时转日级 fallback | `./gradlew test --tests "com.xiaoyi.scheduler.YouzanCustomerRawSyncTaskHandlerTest"` 通过 | 无 |
| 2026-03-26 | [TASK-5-START] 开始执行任务 5：实现单页 `executeChunk()` 与 no-op 空任务兜底 | 待任务完成后统一补充 | 无 |
| 2026-03-26 | [TASK-5-DONE] `executeChunk()` 已按 `windowStart/windowEnd/pageNo/pageSize` 执行单页客户 RAW 写入，并对无数据区间生成显式 no-op chunk | `./gradlew test --tests "com.xiaoyi.scheduler.YouzanCustomerRawSyncTaskHandlerTest"` 通过 | 无 |
| 2026-03-26 | [TASK-6-START] 开始执行任务 6：补齐月份无数据、多页、超限 fallback、单页写入等测试 | 待任务完成后统一补充 | 无 |
| 2026-03-26 | [TASK-6-DONE] 新增 `YouzanCustomerRawSyncTaskHandlerTest` 并扩展 `YouzanRawSyncServiceTest`，覆盖空月份跳过、月级多页、月超限 fallback、day fallback 再超限失败、单页执行和 RAW Upsert | `./gradlew test --tests "com.xiaoyi.scheduler.YouzanCustomerRawSyncTaskHandlerTest" --tests "com.xiaoyi.youzan.YouzanRawSyncServiceTest"` 通过 | 无 |
| 2026-03-26 | [TASK-7-DONE] 本地 feature worktree 启动后，对 `2026-03` 窗口执行真实最小化验证；run `01KMKMPCQ3Q8RH2BRTRKJN2PB3` 共规划 20 个 chunk，前 4 个 chunk 连续 `SUCCESS`，随后按最小化验证要求手动停止 | `./gradlew test` 通过；本地 `./gradlew run` + scheduler API + DB 查询通过 | 已确认接入现有调度系统、planning 生效、chunk 连续执行成功 |
| 2026-03-26 | [TASK-8-BLOCKED] 当前只做了单月最小化验证，未执行 2020 年起完整客户全量回灌，不产出全量基线 | 未执行全量基线 | 如需基线需继续放开长时间 run 并记录 planning/吞吐统计 |

## 10. 版本记录

| 版本 | 日期 | 修改人 | 修改内容 |
| --- | --- | --- | --- |
| v1.3 | 2026-03-26 | OpenCode | 调整有赞用户 RAW 执行语义为“约 100 客户/chunk + 逐个详情回填 RAW”，保留接入现有调度系统 |
| v1.2 | 2026-03-26 | OpenCode | 完成任务 1-7 的代码落地、全量测试与本地最小化真实验证，并记录任务 8 阻塞原因 |
| v1.1 | 2026-03-26 | OpenCode | 完成任务 1-6 的代码落地与聚焦测试验证 |
| v1.0 | 2026-03-26 | OpenCode | 新增有赞用户 RAW 全量同步任务技术方案，明确边界、chunk 策略与可执行任务拆解 |
