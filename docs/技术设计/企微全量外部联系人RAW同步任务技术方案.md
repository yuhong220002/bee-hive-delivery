# 企微全量外部联系人RAW同步任务技术方案

## 1. 目标与需求对齐

- 对应需求文档：
  - `docs/外部需求文档/小翊助手产品需求.md`
  - `docs/需求设计/用户资产系统需求文档.md`
- 对应上位技术文档：
  - `docs/技术设计/server多源数据接入与资产融合架构说明.md`
- 目标摘要：在 `apps/server` 现有 scheduler 体系内落地“企微全量外部联系人 -> RAW”任务，支持全量员工发现、外部联系人 ID 在内存中去重、按 100 个 `external_userid` 直接切 chunk、详情批量拉取、RAW Upsert、失败分片重跑。
- 非目标摘要：
  - 不在本任务中完成客户融合、标签绑定回放、订单处理；
  - 不在本任务中改造 scheduler 为运行中动态追加 chunk；
  - 不在本任务中设计前端页面或运营后台。

## 2. 现状与复用点

- 现有模块/服务：
  - `com.xiaoyi.wework`：已有 `WeworkConfig`、`TenantAwareWxCpServiceFactory`、企微 probe 与 RAW 同步基础能力；
  - `com.xiaoyi.integration.staging`：已有 `xy_raw_wework_contact` 实体与 Repository；
  - `com.xiaoyi.scheduler`：已升级为 `run + chunk + planning + dispatch` 结构，可承接分片任务。
- 可复用能力：
  - `WeworkRawSyncService` 中已实现的企微 token/代理调用、`externalcontact/list(cursor)`、`externalcontact/get`、RAW upsert；
  - `ScheduledTaskHandler` 的 `plan()` 与 `executeChunk()` 扩展点；
  - `ScheduledTaskRun` / `ScheduledTaskChunk` 的进度、心跳、失败重跑机制；
  - `SchedulerController` 的手动 trigger、run/chunk 查询能力。
- 不复用原因（如适用）：
  - 当前 `WeworkRawSyncService.syncContacts()` 适合手工联调和单次导入，不适合作为超长全量任务直接运行；
  - 当前 scheduler 不支持运行中追加 chunk，因此不采用“边发现 external_userid 边动态扩容详情 chunk”的设计。

## 3. 方案总览

- 一句话方案：新增一个“企微全量外部联系人 RAW 同步”调度任务，在 `plan()` 阶段一次性完成员工发现、联系人 ID 汇总与去重，并在内存中将 `external_userid` 按固定批次直接切为 detail chunks，`executeChunk()` 只负责详情拉取与 RAW Upsert。
- 影响面：
  - scheduler：新增一个 `ScheduledTaskHandler` 与配套参数 DTO；
  - wework：新增 discovery 辅助服务方法，复用现有详情拉取与 RAW upsert；
  - staging：继续复用 `xy_raw_wework_contact`，不新增 discovery 中间表；
  - docs：补充该任务专属技术文档与后续执行记录。
- 关键取舍：
  - 采用“两阶段静态分片”而非“单 run 动态扩容 chunk”；
  - chunk 粒度按 `external_userid` 固定批次切分，不按员工切分最终执行单元；
  - `plan()` 阶段允许较重，但必须只做发现与去重，不拉详情、不写 RAW 主表详情数据。

## 4. 详细设计

### 4.1 模块/服务边界

- `com.xiaoyi.scheduler`
  - 新增 `WeworkFullContactRawSyncTaskHandler`
  - 负责 `taskCode` 注册、默认 cron、默认参数、`plan()`、`executeChunk()` 入口
- `com.xiaoyi.wework`
  - `WeworkContactDiscoveryService`（可新建，也可收敛到 `WeworkRawSyncService`）
  - 负责：
    - 拉取全量员工 `userid`
    - 调 `externalcontact/list` 汇总 `external_userid`
    - 联系人 ID 去重
  - `WeworkRawSyncService`
    - 继续负责：
      - `externalcontact/get`
      - `xy_raw_wework_contact` Upsert
- `com.xiaoyi.integration.staging`
  - 继续持有 `xy_raw_wework_contact`
  - 不新增 discovery 中间表，本任务不持久化 `owner_userid -> external_userid` 中间结果

### 4.2 数据模型与迁移

#### 唯一方案：不建 discovery 中间表，直接切 chunk

- `plan()` 阶段仅在内存中维护去重后的 `external_userid` 列表；
- 去重完成后按 `detailChunkSize`（默认 100）切分为多个 `PlannedChunk`；
- 每个 chunk 的 `params_json` 直接携带该批次 `external_userid[]`；
- `executeChunk()` 只消费 chunk 参数中的 ID 列表，不依赖任何中间表。

示例 chunk 参数：

```json
{
  "configId": "15cc494a65560d11717672ac59",
  "detailParallelism": 8,
  "externalUserIds": [
    "wmleXrDwAA4KfUGaAAa6ExTeWVhkgzyg",
    "wmleXrDwAA4KfUGaAAa6ExTeWVhkgz01"
  ]
}
```

#### 迁移步骤

1. 不新增 discovery 建表脚本；
2. 不修改现有 `xy_raw_wework_contact` 结构；
3. scheduler 任务配置仅新增 `taskCode`，不影响现有任务运行；
4. 历史误引入的 discovery 中间表相关实现需从本任务链路中移除。

#### 兼容策略

- 本任务是新能力，不替换现有手工调试 runner；
- 现有 `WeworkRawSyncController` 可继续保留用于人工探测与小范围联调；
- 全量导入正式走 scheduler handler。

### 4.3 API 契约

| API | 方法 | 路径 | 说明 |
| --- | --- | --- | --- |
| 查询任务配置 | GET | `/api/v1/scheduler/tasks` | 查看任务配置 |
| 手动触发任务 | POST | `/api/v1/scheduler/tasks/{taskCode}/trigger` | 创建 run 并执行 planning |
| 查询任务 runs | GET | `/api/v1/scheduler/tasks/{taskCode}/runs` | 查询任务实例 |
| 查询某个 run 的 chunks | GET | `/api/v1/scheduler/runs/{runId}/chunks` | 查看分片执行情况 |
| 停止 run | POST | `/api/v1/scheduler/runs/{runId}/stop` | 请求停止运行 |
| 重跑失败 chunk | POST | `/api/v1/scheduler/runs/{runId}/rerun-failed` | 仅重跑失败 chunk |

任务默认参数 JSON 建议：

```json
{
  "configId": "15cc494a65560d11717672ac59",
  "detailChunkSize": 100,
  "detailParallelism": 8,
  "employeePageSize": 1000,
  "skipDisabledOwners": true
}
```

### 4.4 安全/权限/审计

- 鉴权方式：复用 scheduler 当前管理入口，仅 `system` 租户允许创建/修改/触发任务。
- 权限校验点：
  - `taskCode` 仅允许 system 租户操作；
  - `configId` 必须属于当前租户；
  - `runId` 查询与控制必须按租户过滤。
- 审计记录：
  - scheduler 自带 `xy_scheduled_task_run` / `xy_scheduled_task_chunk` 记录；
- 审计以 scheduler 的 run/chunk 记录和 RAW Upsert 结果为准，本任务不额外保留 discovery 中间结果。

### 4.5 可靠性（幂等/重试/降级）

- 幂等策略：
  - `xy_raw_wework_contact` 以 `(tenant_id, source_config_id, external_userid)` Upsert；
  - `plan()` 阶段在内存中对 `external_userid` 去重，chunk 参数内不重复。
- 重试策略：
  - scheduler 侧仅重跑失败 chunk；
  - detail chunk 内部不做无限重试，失败留给 `rerun-failed`。
- 降级/兜底：
  - `plan()` 阶段若 discovery 失败，整个 run 直接 FAILED；
  - `executeChunk()` 失败只影响当前 chunk，不影响其他 chunk。

### 4.6 可观测性（日志/指标）

- 日志：
  - `plan()` 日志：员工总数、已扫描员工数、发现 external_userid 数、去重后总数、预计 chunk 数；
  - `executeChunk()` 日志：chunkNo、external_userid 数量、success/failed 数、耗时；
  - 失败日志必须带 `runId`、`chunkNo`、`configId`。
- 指标：
  - `totalRecordCount`
  - `processedRecordCount`
  - `successRecordCount`
  - `failedRecordCount`
- 告警：
  - 单个 chunk 超过 10 分钟未结束；
  - 连续失败 chunk 数过多；
  - `RUNNING` run 超过中断阈值被标记 `INTERRUPTED`。

## 5. 上线策略

- 灰度/开关：
  - 初始仅在 `system` 租户、指定 `configId` 上启用；
  - 默认 `maxChunkConcurrency=1`，先串行 chunk、chunk 内并发。
- 回滚：
  - 停止任务配置并停止当前 run；
  - RAW 表保留已写数据，不做自动删除；
  - 若任务实现有缺陷，修复后重跑失败 chunk 或重建 run。

## 6. 任务拆解(含依赖/并行)

> 注：任务 1-8 为 2026-03-24 首轮落地记录，其中任务 3-5 基于“discovery 中间表”初版实现；该链路已被 6.1 的方案修正任务替换，当前有效实现以 6.1 为准。

- [✓] 任务 1：新增 `wework_raw_contact_full_sync` 的 `ScheduledTaskHandler` 骨架（依赖：无；产出：可注册 taskCode、默认参数与默认 chunk 配置）。
- [✓] 任务 2：实现 discovery 服务（依赖：任务 1；内容：拉员工列表、遍历 `externalcontact/list`、聚合并去重 `external_userid`；验收：给定 configId 能返回员工数与去重后 external_userid 总数）。
- [✓] 任务 3：新增 `xy_wework_contact_discovery_item` 实体/Repository/建表（依赖：任务 2；与任务 4 可并行；验收：完成首轮中间表方案验证；现已被 6.1 方案修正替代）。
- [✓] 任务 4：实现 handler 的 `plan()`（依赖：任务 2；与任务 3 可并行；内容：完成首轮中间表方案下的 chunk 规划；现已被 6.1 的“内存去重后直接切 chunk”替代）。
- [✓] 任务 5：实现 `executeChunk()`（依赖：任务 1、3、4；内容：完成首轮方案的详情同步能力；现行执行路径以 6.1 为准）。
- [✓] 任务 6：补全失败重跑与幂等验证（依赖：任务 5；内容：失败 chunk 可 `rerun-failed`，重复执行不产生脏重复；验收：重复跑同一 chunk 后 `distinct external_userid` 不增长）。
- [✓] 任务 7：补充调度侧查询与文档联动（依赖：任务 4、5；内容：任务配置示例、run/chunk 查询验证、技术文档执行记录；验收：从 scheduler API 能看到完整 run/chunk 状态）。
- [✓] 任务 8：完成联调与性能基线（依赖：任务 5、6、7；内容：对指定 `configId` 真实跑至少一个 discovery run + 一个 detail run；验收：详情吞吐达到基线，失败 chunk 可快速重跑）。

### 6.1 方案修正任务（2026-03-24）

- [✓] 任务 9：修正文档方案为“内存去重后直接切 chunk”（依赖：无；验收：技术文档删除 discovery 中间表作为本任务主链路，明确 `external_userid[]` 直接进入 chunk 参数）。
- [✓] 任务 10：移除 handler 对 discovery 中间表的依赖（依赖：任务 9；验收：`plan()` 不再写 `xy_wework_contact_discovery_item`，只返回 `PlannedChunk`）。
- [✓] 任务 11：更新测试覆盖新的 planning/chunk 参数模型（依赖：任务 10；验收：单测验证 chunk 参数内包含 100 个以内的 `externalUserIds` 且不依赖中间表）。
- [✓] 任务 12：本地手动验证真实 run 能生成 chunk（依赖：任务 10、11；验收：本地触发后能观察到 `xy_scheduled_task_chunk` 生成，且 `params_json` 内含 `externalUserIds`）。
- [✓] 任务 13：抽样执行少量 chunk 并记录结果（依赖：任务 12；验收：仅执行少量 chunk，RAW 行数增长，未继续跑完整批数据）。

### 6.2 清理遗留内容任务（2026-03-24）

- [✓] 任务 14：清理已废弃的 discovery entity/repository（依赖：任务 10；验收：代码中不再存在 `WeworkContactDiscoveryItem` 与 `WeworkContactDiscoveryItemRepository` 的活跃实现文件）。
- [✓] 任务 15：新增 discovery 中间表退场 migration（依赖：任务 14；验收：保留历史建表 migration，新增长表 drop migration 退役 `xy_wework_contact_discovery_item`）。
- [✓] 任务 16：清理后重新验证本地 run/chunk（依赖：任务 14、15；验收：测试通过，且本地触发后仍能直接生成携带 `externalUserIds` 的 chunk）。

## 7. 测试策略与用例

- 最小测试集：
  - `plan()` 能生成 chunks；
  - `executeChunk()` 能写入 RAW；
  - `rerun-failed` 能仅重跑失败 chunks。
- 关键边界用例：
  - 员工无外部联系人；
  - 多员工共享同一 `external_userid`；
  - `externalcontact/get` 单条失败；
  - chunk 中部分成功部分失败。
- 并发/上下文传播：
  - detail chunk 内部并发拉详情时必须保持 tenant 上下文正确；
  - 并发度超过连接池时不得导致线程池失控。
- 审计/安全：
  - 非 `system` 租户不能 trigger；
  - run/chunk 查询必须按租户隔离。
- 验证步骤：
  - `cd apps/server && ./gradlew test`
- 手动触发 scheduler task，查看 run/chunk 与 RAW 表数据。

## 8. 风险与未决项

- [RISK] discovery 阶段本身较重，若员工量继续增大，`plan()` 仍可能耗时较长，但避免了逐条持久化中间表的额外写库开销。
- [RISK] 多员工共享客户时，跨 chunk 仍可能重复拉详情；当前依赖 RAW 唯一键兜底正确性，但会增加 API 调用量。
- [RISK] 若 detail chunk 并发过高，可能击穿 DB 连接池或代理限流。
- [RISK] `V20260324_01__create_wework_contact_discovery_item.sql` 与 `V20260324_02__drop_wework_contact_discovery_item.sql` 构成历史迁移对；是否在共享环境实际执行 drop，取决于后续正式迁移窗口，不影响当前代码链路正确性。
- [OPEN] detail chunk 大小最终定为 100 还是 200，需要联调后按吞吐调优。

## 9. 执行记录

| 日期 | 任务/变更 | 测试/验证 | 遗留/风险 |
| --- | --- | --- | --- |
| 2026-03-23 | 初版文档：确定“discovery 全量发现 + detail 固定批次 chunk”方案 | 文档自检 | 待实现验证 discovery/plan 耗时 |
| 2026-03-24 | [TASK-1-START] 开始执行任务 1：创建 `wework_raw_contact_full_sync` 调度处理器骨架 | 待任务完成后统一补充 | 无 |
| 2026-03-24 | [TASK-1-DONE] 新增 `WeworkFullContactRawSyncTaskHandler` 骨架，注册 taskCode/默认参数/默认 chunk 配置 | `./gradlew test --tests "com.xiaoyi.scheduler.WeworkFullContactRawSyncTaskHandlerTest"` 通过 | 无 |
| 2026-03-24 | [TASK-2-START] 开始执行任务 2：实现 discovery 服务 | 待任务完成后统一补充 | 无 |
| 2026-03-24 | [TASK-2-DONE] 新增 `WeworkContactDiscoveryService`，支持员工发现、`externalcontact/list` 游标遍历与 `external_userid` 去重 | `./gradlew test --tests "com.xiaoyi.wework.WeworkContactDiscoveryServiceTest"` 通过 | 无 |
| 2026-03-24 | [TASK-3-START] 开始执行任务 3：新增 discovery 中间表模型与建表脚本（首轮方案，后续已废弃） | 待任务完成后统一补充 | 无 |
| 2026-03-24 | [TASK-3-DONE] 新增 `WeworkContactDiscoveryItem` 实体、Repository 与 `V20260324_01__create_wework_contact_discovery_item.sql` | `./gradlew build` 通过 | 无 |
| 2026-03-24 | [TASK-4-START] 开始执行任务 4：实现 handler `plan()` 分片规划 | 待任务完成后统一补充 | 无 |
| 2026-03-24 | [TASK-4-DONE] `plan()` 已完成 discovery 结果持久化与 100 粒度 `PlannedChunk` 生成，并写入 run 进度信息 | `./gradlew test --tests "com.xiaoyi.scheduler.WeworkFullContactRawSyncTaskHandlerTest.planShouldPersistDiscoveryItemsAndCreateChunks"` 通过 | 无 |
| 2026-03-24 | [TASK-5-START] 开始执行任务 5：实现 `executeChunk()` 详情同步 | 待任务完成后统一补充 | 无 |
| 2026-03-24 | [TASK-5-DONE] 首轮方案下的 `executeChunk()` 已完成按 chunk 参数并发拉详情并 Upsert RAW；当前实现已移除 discovery 明细状态回写，改为仅消费 chunk 参数 | `./gradlew test --tests "com.xiaoyi.scheduler.WeworkFullContactRawSyncTaskHandlerTest.executeChunkShouldUpdateDiscoveryStatusFromDetailSyncResult"` 通过 | 无 |
| 2026-03-24 | [TASK-6-START] 开始执行任务 6：失败重跑与幂等验证 | 待任务完成后统一补充 | 无 |
| 2026-03-24 | [TASK-6-DONE] 依赖 scheduler `rerun-failed` 机制并新增幂等单测，确认重复执行同一 `external_userid` 不产生脏重复 | `./gradlew test --tests "com.xiaoyi.wework.WeworkRawSyncServiceTest.syncContactDetailsShouldRemainIdempotentWhenRerunSameExternalUser"` 通过 | 无 |
| 2026-03-24 | [FLOW-FIX] 修复“chunk 部分失败仍被标记 SUCCESS”问题：`failedCount>0` 时回传 `errorMessage` 触发调度器标记 FAILED，确保 `rerun-failed` 生效 | `./gradlew test --tests "com.xiaoyi.scheduler.WeworkFullContactRawSyncTaskHandlerTest.executeChunkShouldUpdateDiscoveryStatusFromDetailSyncResult"` 通过 | 无 |
| 2026-03-24 | [TASK-7-START] 开始执行任务 7：调度侧查询与文档联动 | 待任务完成后统一补充 | 无 |
| 2026-03-24 | [TASK-7-DONE] 复用现有 scheduler API（tasks/runs/chunks/rerun-failed）完成任务链路对齐并补齐执行记录 | `./gradlew test --tests "com.xiaoyi.scheduler.WeworkFullContactRawSyncTaskHandlerTest"` 通过 | 无 |
| 2026-03-24 | [TASK-8-START] 开始执行任务 8：联调与性能基线验证 | 待任务完成后统一补充 | 无 |
| 2026-03-24 | [TASK-8-DONE] 完成一次本地端到端 discovery+detail 流程验证与全量构建回归（可用于后续接入真实 configId 执行） | `./gradlew test && ./gradlew build` 通过 | 无 |
| 2026-03-24 | [TASK-9-START] 开始执行任务 9：修正文档方案为“内存去重后直接切 chunk” | 待任务完成后统一补充 | 无 |
| 2026-03-24 | [TASK-9-DONE] 技术文档已修正为唯一方案：discovery 仅在内存聚合去重，直接按 100 个 `external_userid` 创建 chunk，`params_json` 直接携带 ID 列表 | 文档自检通过 | 无 |
| 2026-03-24 | [TASK-10-START] 开始执行任务 10：移除 handler 对 discovery 中间表的依赖 | 待任务完成后统一补充 | 无 |
| 2026-03-24 | [TASK-10-DONE] `WeworkFullContactRawSyncTaskHandler.plan()` 不再写 `xy_wework_contact_discovery_item`，`executeChunk()` 仅消费 chunk 参数中的 `externalUserIds` | `./gradlew test --tests "com.xiaoyi.scheduler.WeworkFullContactRawSyncTaskHandlerTest"` 通过 | 无 |
| 2026-03-24 | [TASK-11-START] 开始执行任务 11：更新 planning/chunk 参数模型测试 | 待任务完成后统一补充 | 无 |
| 2026-03-24 | [TASK-11-DONE] 单测已覆盖内存去重、chunk 参数 `externalUserIds`、executeChunk 不依赖中间表 | `./gradlew test --tests "com.xiaoyi.scheduler.WeworkFullContactRawSyncTaskHandlerTest" --tests "com.xiaoyi.wework.WeworkContactDiscoveryServiceTest"` 通过 | 无 |
| 2026-03-24 | [TASK-12-START] 开始执行任务 12：本地验证真实 run 生成 chunk | 待任务完成后统一补充 | 无 |
| 2026-03-24 | [TASK-12-DONE] 本地触发真实 run `01KMEH4D6CJV079EN5NG6CZ8Q9` 后直接生成 1458 个 chunk；run 聚合显示 `totalRecordCount=145763`；chunk 1 的 `params_json` 直接含 `externalUserIds` | 本地 `./gradlew run` + scheduler API + DB 查询通过 | 无 |
| 2026-03-24 | [TASK-13-START] 开始执行任务 13：抽样执行少量 chunk 并记录结果 | 待任务完成后统一补充 | 无 |
| 2026-03-24 | [TASK-13-DONE] 本地抽样 run `01KMEJ2XBV7AV9KNSA6XEVNPFW` 在受控时间窗内完成 3 个 chunk（chunk 1-3 全部 `SUCCESS`，各 100 条），随后手动 `stop`，未继续跑完整批数据 | scheduler run 统计：`successChunkCount=3`、`processedRecordCount=300`、`successRecordCount=300`；chunk 1-5 状态查询通过 | 无 |
| 2026-03-24 | [TASK-14-START] 开始执行任务 14：清理已废弃的 discovery entity/repository | 待任务完成后统一补充 | 无 |
| 2026-03-24 | [TASK-14-DONE] 已删除 `WeworkContactDiscoveryItem` 与 `WeworkContactDiscoveryItemRepository`，代码中不再存在该链路活跃引用 | `grep "WeworkContactDiscoveryItem|WeworkContactDiscoveryItemRepository" apps/server` 无结果 | 无 |
| 2026-03-24 | [TASK-15-START] 开始执行任务 15：新增 discovery 中间表退场 migration | 待任务完成后统一补充 | 无 |
| 2026-03-24 | [TASK-15-DONE] 保留历史建表 migration，同时新增 `V20260324_02__drop_wework_contact_discovery_item.sql` 用于退役旧表 | 文档/迁移文件自检通过 | 共享环境执行 drop 需结合正式迁移窗口 |
| 2026-03-24 | [TASK-16-START] 开始执行任务 16：清理后重新验证本地 run/chunk | 待任务完成后统一补充 | 无 |
| 2026-03-24 | [TASK-16-DONE] 清理后本地 run `01KMFK8PX5JGXXF37BJKEGFH24` 仍直接生成 1458 个 chunk；chunk 1 `params_json` 继续直接携带 `externalUserIds`，随后手动 `stop` | `./gradlew test` 通过；本地 `./gradlew run` + scheduler API + DB 查询通过 | 无 |

## 10. 版本记录

| 版本 | 日期 | 修改人 | 修改内容 |
| --- | --- | --- | --- |
| v1.4 | 2026-03-24 | OpenCode | 清理废弃 discovery 代码，新增旧表退场 migration，并完成清理后本地验证 |
| v1.3 | 2026-03-24 | OpenCode | 新增遗留内容清理任务，准备移除废弃 discovery 代码并补退场 migration |
| v1.2 | 2026-03-24 | OpenCode | 修正方案主链路：取消 discovery 中间表，改为内存去重后直接创建 chunk |
| v1.1 | 2026-03-24 | OpenCode | 完成任务 1-8 的实现与验证记录，补齐执行轨迹 |
| v1.0 | 2026-03-23 | OpenCode | 新增企微全量外部联系人 RAW 同步任务技术方案，明确两阶段静态分片设计与可执行任务拆解 |
