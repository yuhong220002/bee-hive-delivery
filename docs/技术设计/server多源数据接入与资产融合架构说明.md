# server多源数据接入与资产融合架构说明

## 1. 目标与需求对齐

- 对应业务文档：`docs/外部需求文档/小翊助手产品需求.md`
- 对应需求文档（本次执行需同步改造并保持术语一致）：
  - `docs/需求设计/用户资产系统需求文档.md`
  - `docs/需求设计/用户标签系统需求文档.md`
- 对应既有技术文档（本次执行需同步改造并保持实现边界一致）：
  - `docs/技术设计/用户资产系统技术方案.md`
  - `docs/技术设计/用户标签系统技术方案.md`

- 对齐目标：明确 `apps/server` 如何接入企业微信、有赞等外部系统，并把外部用户、标签、订单等数据融合为本系统的核心资产数据。
- 目标摘要：
  - 外部系统数据进入 `server` 后，不直接作为 SCRM 主数据使用；
  - 所有外部数据先进入接入层/原始层，再进入融合层，最终沉淀到租户拥有的核心资产表；
  - 核心资产围绕：租户、租户客户、客户标签、客户订单；
  - 允许多来源共同贡献同一客户画像。
- 非目标摘要：
  - 本文档不定义前端页面；
  - 本文档不覆盖全部第三方平台，只以企业微信、有赞为当前首批来源；
  - 本文档不展开 AI 运营编排、营销自动化规则引擎的细节实现。

### 1.1 当前生效范围（vCurrent）

- 只实现：
  - RAW 层 5 张表（企微联系人/标签、有赞客户/标签/订单）；
  - 映射层表 `xy_customer_asset_source_mapping`；
  - 标签映射层表 `xy_customer_tag_source_mapping`；
  - 融合错误记录表 `xy_fusion_error_log`；
  - 人工触发三方同步到 RAW；
  - 人工触发标签定义融合、客户融合、标签绑定回放、订单融合；
  - **手动触发融合接口**（RAW → 核心资产）。
- 不实现：
  - 自动融合（写入 RAW 后自动触发）；
  - Webhook 实时同步；
  - 定时任务自动调度与同步运行态控制表；
  - 自动跨源合并（unionid/手机号匹配）；
  - 标签映射配置表与跨源标签人工归并；
  - 置信度模型与人工审核队列。
- 命名约定：
  - RAW 层：`xy_raw_{source}_{resource}`（如 `xy_raw_wework_contact`）
  - 核心资产层：`xy_customer_{resource}`（如 `xy_customer_asset`）
  - 映射层：`xy_customer_{resource}_source_mapping`

### 1.2 替换式改造原则（本次方案强约束）

- 本方案是**替换式改造**，不是增量兼容改造：执行时直接把既有 `userasset` / `usertag` 语义、接口、表名、包名、测试和文档整体切换到 `customerasset` / `customertag`。
- 本方案**不保留兼容期**：不提供 `/api/v1/user-assets`、`/api/v1/user-tags` 等旧路径的并行保留，不维护双写或双模型。
- 本方案**不设计数据迁移流程**：默认适用场景为开发期或可重建环境，允许旧 `xy_user_*` 表直接退出实现范围；执行前需由任务负责人确认当前环境不存在必须保留的生产数据。
- 本方案**不建设自动同步控制面**：第一版只要求人工把第三方数据同步到 RAW，再人工按阶段触发融合与回放。
- 本方案**复用现有来源配置表**：企微连接直接使用 `WeworkConfig`，有赞连接直接使用 `YouzanCredential`；不新增独立 `source_connection` 或 `sync_job_run` 表。
- 旧文档与旧代码必须在同一执行窗口内同步修改；若仅改代码、不改文档，或仅改新文档、不处理旧文档，视为未完成。
- 本文档中的任务拆解、接口契约和边界说明以“工程师拿到后可直接开工”为准，不允许依赖口头约定。

### 1.3 现状与已实现基础

#### 1.3.1 基础设施

- 多租户基础：`docs/技术设计/多租户系统.md`，`X-Tenant-Id` Header 强制隔离
- 有赞接入：`com.xiaoyi.youzan`，已完成 `YouzanCredential` 凭证存储、token 缓存、客户/标签/订单探测
- 企微接入：`com.xiaoyi.wework`，已完成 `WeworkConfig` 配置表、SDK、标签组/外部联系人探测
- 第一版连接约束：每租户每来源仅允许一套生效配置；RAW 与映射记录均通过 `source_type + source_config_id` 指向具体来源配置实例。

#### 1.3.2 需要修改的现有代码（重点标注）

| 模块 | 现有路径 | 修改内容 |
| --- | --- | --- |
| **用户资产** | `com.xiaoyi.userasset` | 包名改为 `customerasset`，类名 `UserAsset` → `CustomerAsset` |
| | `UserAsset.java` | 表名 `xy_user_asset` → `xy_customer_asset`，新增字段（见 3.2.4） |
| | `UserAssetController.java` | API 路径 `/user-assets` → `/customer-assets` |
| | 所有 DTO/Service/Repository | 类名前缀 `UserAsset` → `CustomerAsset` |
| **用户标签** | `com.xiaoyi.usertag` | 包名改为 `customertag` |
| | `UserTag.java` | 表名 `xy_user_tag` → `xy_customer_tag` |
| | `UserTagGroup.java` | 表名 `xy_user_tag_group` → `xy_customer_tag_group` |
| | `UserTagBinding.java` | 表名 `xy_user_tag_binding` → `xy_customer_tag_binding`，列名 `user_id` → `asset_id` |
| | `UserTagHistory.java` | 表名 `xy_user_tag_history` → `xy_customer_tag_history` |
| | 所有 Controller | API 路径 `/user-tags` → `/customer-tags` 等 |
| | 所有 DTO/Service/Repository | 类名前缀 `UserTag` → `CustomerTag` |

#### 1.3.3 同步改造矩阵（执行时必须一起完成）

| 类别 | 路径/范围 | 同步要求 |
| --- | --- | --- |
| 需求文档 | `docs/需求设计/用户资产系统需求文档.md` | 术语从 `user asset` 切换到 `customer asset`，把“外部平台接入非目标”改为本期已纳入范围 |
| 需求文档 | `docs/需求设计/用户标签系统需求文档.md` | 术语从 `user tag` 切换到 `customer tag`，同步更新 API、表名、绑定关系命名 |
| 技术文档 | `docs/技术设计/用户资产系统技术方案.md` | 标记为被当前方案替换，删除旧 `/user-assets`、`xy_user_asset` 设计 |
| 技术文档 | `docs/技术设计/用户标签系统技术方案.md` | 标记为被当前方案替换，删除旧 `/user-tags`、`xy_user_tag*` 设计 |
| 代码包 | `apps/server/src/main/java/com/xiaoyi/userasset` | 整包改名为 `com.xiaoyi.customerasset`，同步改类名、表名、路由、测试引用 |
| 代码包 | `apps/server/src/main/java/com/xiaoyi/usertag` | 整包改名为 `com.xiaoyi.customertag`，同步改类名、表名、列名、路由、测试引用 |
| 现有控制器 | `apps/server/src/main/java/com/xiaoyi/userasset/controller/*`、`apps/server/src/main/java/com/xiaoyi/usertag/controller/*` | 全部切换为 `customer-*` 路径，不保留旧路径 |
| 现有测试 | `apps/server/src/test/java/**/userasset/**`、`apps/server/src/test/java/**/usertag/**` | 用新包名/新接口/新表名重写断言，不保留旧语义 |
| 新增模块 | `apps/server/src/main/java/com/xiaoyi/integration/**`、`apps/server/src/main/java/com/xiaoyi/customerorder/**` | 与改造后的 `customerasset` / `customertag` 保持统一命名和契约 |

## 2. 方案总览

- 一句话方案：`server` 作为"多源接入 + 数据融合 + 核心资产沉淀"中台，外部系统仅作为来源系统，SCRM 应用统一消费本系统沉淀后的租户核心资产。
- 影响面：
  - 数据层：新增 RAW 层 5 张表、客户映射层 1 张表、标签映射层 1 张表、错误记录 1 张表；核心资产层改名
  - 应用层：新增**人工同步接口**、**手动融合接口**
  - **现有代码改造**：userasset → customerasset，usertag → customertag
- 数据主线：
  1. 人工触发第三方同步（企微/有赞）
  2. 原始数据落地（RAW 层，Upsert 模式）
  3. 人工触发标签定义融合
  4. **手动触发**客户融合 / 标签绑定回放 / 订单融合
  5. SCRM 业务统一读取核心资产表

### 2.2 企微联系人 RAW 拉取主链路

- 第一版企微联系人 RAW 拉取以“全企业员工列表”为入口，不再以客户群群主反推联系人作为主路径。
- 具体顺序固定为：
  1. 使用 `user.list` 从根部门 `department_id=1`、`fetch_child=1` 拉取可见范围内全部员工 `userid`；
  2. 对每个员工调用 `externalcontact/list` 拉取其负责的全部外部联系人 ID 列表；
  3. 对每个 `external_userid` 调用 `externalcontact/get` 拉取详情；
  4. 以 `(tenant_id, source_config_id, external_userid)` 为唯一键 Upsert 写入 `xy_raw_wework_contact`。
- 客户群 -> 群主 -> 联系人 这条链路仅保留为 probe / 辅助排障手段，不再作为 RAW 主同步方案。
- 企微联系人 RAW 同步必须打印阶段性进度日志：员工总数、当前员工序号、当前员工联系人数量、详情写入成功数、失败数。

### 2.1 架构图

```mermaid
flowchart TB
    subgraph EXT[外部系统]
        WW[企业微信]
        YZ[有赞]
    end

    subgraph INBOUND[接入层]
        WWC[WeWork Connector]
        YZC[Youzan Connector]
    end

    subgraph RAW[原始层 / Staging]
        RWC[xy_raw_wework_contact]
        RWT[xy_raw_wework_tag]
        RYC[xy_raw_youzan_customer]
        RYT[xy_raw_youzan_tag]
        RYO[xy_raw_youzan_order]
    end

    subgraph FUSION[融合层]
        API[手动融合接口]
        ERR[xy_fusion_error_log]
    end

    subgraph CORE[核心资产层]
        TU[xy_customer_asset]
        TTG[xy_customer_tag_group]
        TT[xy_customer_tag]
        TUT[xy_customer_tag_binding]
        TO[xy_customer_order]
        MAP[xy_customer_asset_source_mapping]
    end

    WW --> WWC
    YZ --> YZC
    WWC --> RWC
    WWC --> RWT
    YZC --> RYC
    YZC --> RYT
    YZC --> RYO
    RWC --> API
    RYC --> API
    API --> TU
    API --> MAP
    API -.融合失败.-> ERR
```

## 3. 详细设计

### 3.1 模块边界

| 模块 | 职责 | 代码包 | 状态 |
| --- | --- | --- | --- |
| `integration-wework` | 企微人工同步 | `com.xiaoyi.wework` | 已有，需扩展 |
| `integration-youzan` | 有赞人工同步 | `com.xiaoyi.youzan` | 已有，需扩展 |
| `integration-staging` | RAW 层表 | `com.xiaoyi.integration.staging` | **新增** |
| `integration-fusion` | 人工融合与回放接口 | `com.xiaoyi.integration.fusion` | **新增** |
| `customerasset` | 客户资产 | `com.xiaoyi.customerasset` | **现有改造** |
| `customertag` | 客户标签 | `com.xiaoyi.customertag` | **现有改造** |
| `customerorder` | 客户订单 | `com.xiaoyi.customerorder` | **新增** |

### 3.2 数据模型与替换约束

#### 3.2.0 替换约束与执行前提

- 本文档中的表名变更属于**替换式落库**：代码实体切换到新表名后，以新表名为唯一生效模型。
- 本次方案不编写旧表到新表的迁移脚本，也不保留旧实体到旧表的访问入口。
- 执行前提：执行环境允许重建或确认旧 `xy_user_*` 表数据无需保留；若前提不成立，本方案不得直接执行，需先回到需求/技术评审补迁移方案。
- 所有唯一约束、索引名、外键列名必须和新模型一起同步切换，禁止出现“表已改名、列语义仍保留旧 user 命名”的半重构状态。
- schema 落地方式由本次执行任务显式负责：即使不做迁移，也必须交付可执行的建表/改表/改约束 DDL 或等价落库实现，不能只停留在 Entity 改名。
- 第一版不新增独立来源连接表；RAW 和映射表中统一使用 `source_config_id` 指向 `WeworkConfig.id` 或 `YouzanCredential.id`。

#### 3.2.1 RAW 层表结构（5 张表，新增）

**设计原则**：
- 按来源系统分表，Upsert 模式（同一外部 ID 只保留最新版本）
- `sync_status` 表示"数据拉取状态"，与融合无关
- 拉取失败后保留 RAW 记录与错误信息，由操作者人工再次调用同步接口重试
- 企微联系人 RAW 同步默认采用“员工列表 -> 联系人列表 -> 详情”三级抓取，不以群聊推导联系人覆盖面

##### `xy_raw_wework_contact`（企微联系人）

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| `id` | varchar(26) PK | ULID |
| `tenant_id` | varchar(26) NOT NULL | 租户 |
| `source_config_id` | varchar(26) NOT NULL | 对应 `WeworkConfig.id` |
| `external_userid` | varchar(128) NOT NULL | 企微外部联系人 ID |
| `source_updated_at` | timestamp NULL | 来源更新时间 |
| `payload_json` | text NOT NULL | 完整原始 JSON |
| `sync_status` | varchar(16) NOT NULL | `PENDING`/`SUCCESS`/`FAILED`（拉取状态） |
| `error_message` | text NULL | 拉取错误信息 |
| `created_time` | timestamp NOT NULL | |
| `updated_time` | timestamp NOT NULL | |

索引：`UNIQUE(tenant_id, source_config_id, external_userid)`、`INDEX(tenant_id, sync_status)`

##### `xy_raw_wework_tag`（企微标签）

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| `id` | varchar(26) PK | ULID |
| `tenant_id` | varchar(26) NOT NULL | 租户 |
| `source_config_id` | varchar(26) NOT NULL | 对应 `WeworkConfig.id` |
| `tag_type` | varchar(16) NOT NULL | `GROUP`/`TAG` |
| `source_tag_id` | varchar(128) NOT NULL | 企微标签 ID 或标签组 ID |
| `group_id` | varchar(128) NULL | 所属标签组 ID（TAG 类型时） |
| `payload_json` | text NOT NULL | 完整原始 JSON |
| `sync_status` | varchar(16) NOT NULL | 拉取状态 |
| `error_message` | text NULL | |
| `created_time` | timestamp NOT NULL | |
| `updated_time` | timestamp NOT NULL | |

索引：`UNIQUE(tenant_id, source_config_id, tag_type, source_tag_id)`、`INDEX(tenant_id, sync_status)`

##### `xy_raw_youzan_customer`（有赞客户）

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| `id` | varchar(26) PK | ULID |
| `tenant_id` | varchar(26) NOT NULL | 租户 |
| `source_config_id` | varchar(26) NOT NULL | 对应 `YouzanCredential.id` |
| `yz_open_id` | varchar(128) NOT NULL | 有赞客户 ID |
| `external_userid` | varchar(128) NULL | 关联的企微外部用户 ID（二次调用获取） |
| `external_userid_status` | varchar(16) NULL | `PENDING`/`SUCCESS`/`NOT_BINDING`/`FAILED` |
| `source_updated_at` | timestamp NULL | |
| `payload_json` | text NOT NULL | |
| `sync_status` | varchar(16) NOT NULL | 拉取状态 |
| `error_message` | text NULL | |
| `created_time` | timestamp NOT NULL | |
| `updated_time` | timestamp NOT NULL | |

索引：`UNIQUE(tenant_id, source_config_id, yz_open_id)`、`INDEX(tenant_id, sync_status)`、`INDEX(tenant_id, external_userid)`

**有赞 external_userid 二次获取机制**：
- 第 1 步：人工触发有赞客户同步，先以 `yz_open_id` 为唯一键写入 `xy_raw_youzan_customer`，此时 `external_userid_status=PENDING`。
- 第 2 步：人工触发 external_userid 补全接口，通过有赞侧绑定查询接口拉取关联企微 `external_userid`。
- 第 3 步：若拿到值，则写入 `external_userid` 且状态置为 `SUCCESS`；若明确未绑定，则置为 `NOT_BINDING`；若接口异常，则置为 `FAILED`。
- 第 4 步：客户融合仅在 `external_userid_status in (SUCCESS, NOT_BINDING)` 时允许执行；`PENDING` / `FAILED` 直接拒绝并记录错误，避免使用不完整关联数据。

##### `xy_raw_youzan_tag`（有赞标签）

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| `id` | varchar(26) PK | ULID |
| `tenant_id` | varchar(26) NOT NULL | 租户 |
| `source_config_id` | varchar(26) NOT NULL | 对应 `YouzanCredential.id` |
| `tag_type` | varchar(16) NOT NULL | `GROUP`/`TAG` |
| `source_tag_id` | varchar(128) NOT NULL | |
| `group_id` | varchar(128) NULL | |
| `payload_json` | text NOT NULL | |
| `sync_status` | varchar(16) NOT NULL | |
| `error_message` | text NULL | |
| `created_time` | timestamp NOT NULL | |
| `updated_time` | timestamp NOT NULL | |

索引：`UNIQUE(tenant_id, source_config_id, tag_type, source_tag_id)`、`INDEX(tenant_id, sync_status)`

##### `xy_raw_youzan_order`（有赞订单）

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| `id` | varchar(26) PK | ULID |
| `tenant_id` | varchar(26) NOT NULL | 租户 |
| `source_config_id` | varchar(26) NOT NULL | 对应 `YouzanCredential.id` |
| `tid` | varchar(128) NOT NULL | 有赞订单号 |
| `yz_open_id` | varchar(128) NULL | 买家 |
| `source_updated_at` | timestamp NULL | |
| `payload_json` | text NOT NULL | |
| `sync_status` | varchar(16) NOT NULL | |
| `error_message` | text NULL | |
| `created_time` | timestamp NOT NULL | |
| `updated_time` | timestamp NOT NULL | |

索引：`UNIQUE(tenant_id, source_config_id, tid)`、`INDEX(tenant_id, sync_status)`、`INDEX(tenant_id, yz_open_id)`

#### 3.2.2 映射层表结构（2 张表，新增）

##### `xy_customer_asset_source_mapping`

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| `id` | varchar(26) PK | ULID |
| `tenant_id` | varchar(26) NOT NULL | 租户 |
| `source_type` | varchar(32) NOT NULL | `wework`/`youzan` |
| `source_config_id` | varchar(26) NOT NULL | 对应来源配置主键 |
| `source_user_id` | varchar(128) NOT NULL | 外部用户 ID |
| `asset_id` | varchar(26) NOT NULL | 关联 `xy_customer_asset.id` |
| `status` | varchar(16) NOT NULL | `ACTIVE`/`UNLINKED` |
| `created_time` | timestamp NOT NULL | |
| `updated_time` | timestamp NOT NULL | |

索引：`UNIQUE(tenant_id, source_type, source_config_id, source_user_id)`、`INDEX(tenant_id, asset_id)`

##### `xy_customer_tag_source_mapping`

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| `id` | varchar(26) PK | ULID |
| `tenant_id` | varchar(26) NOT NULL | 租户 |
| `source_type` | varchar(32) NOT NULL | `wework`/`youzan` |
| `source_config_id` | varchar(26) NOT NULL | 对应来源配置主键 |
| `source_tag_id` | varchar(128) NOT NULL | 外部标签 ID |
| `tag_id` | varchar(26) NOT NULL | 关联 `xy_customer_tag.id` |
| `created_time` | timestamp NOT NULL | |
| `updated_time` | timestamp NOT NULL | |

索引：`UNIQUE(tenant_id, source_type, source_config_id, source_tag_id)`、`INDEX(tenant_id, tag_id)`

#### 3.2.3 融合错误记录表（1 张表，新增）

##### `xy_fusion_error_log`

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| `id` | varchar(26) PK | ULID |
| `tenant_id` | varchar(26) NOT NULL | 租户 |
| `source_type` | varchar(32) NOT NULL | `wework`/`youzan` |
| `resource_type` | varchar(32) NOT NULL | `customer`/`tag`/`order` |
| `raw_record_id` | varchar(26) NOT NULL | 关联 RAW 表记录 ID |
| `source_record_id` | varchar(128) NOT NULL | 外部系统记录 ID |
| `error_type` | varchar(32) NOT NULL | `USER_NOT_FOUND`/`MAPPING_CONFLICT`/`FIELD_INVALID`/`UNKNOWN` |
| `error_message` | text NOT NULL | 错误详情 |
| `resolved` | boolean DEFAULT false | 是否已处理 |
| `resolved_at` | timestamp NULL | 处理时间 |
| `resolved_by` | varchar(26) NULL | 处理人 |
| `created_time` | timestamp NOT NULL | |

索引：`INDEX(tenant_id, resolved, created_time)`、`INDEX(tenant_id, source_type, resource_type)`

#### 3.2.4 核心资产层修改（现有表改造）

##### `xy_customer_asset`（原 `xy_user_asset`，需改造）

**新增字段**：

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| `avatar` | varchar(512) NULL | 头像 URL |
| `gender` | int NULL | 性别：0 未知 / 1 男 / 2 女 |
| `company` | varchar(256) NULL | 公司名称 |
| `remark` | varchar(512) NULL | 备注 |

**现有字段保留**：`id`、`tenant_id`、`display_name`、`mobile`、`email`、`status`、`created_time`、`updated_time`

**补充约束**：
- 现有唯一约束语义保持不变，但约束名需随表名和实体名同步改到 `customer` 前缀。
- 字段 `remark` 属于敏感文本，日志输出时只允许打摘要或 debug 脱敏值。

##### `xy_customer_order`（新增）

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| `id` | varchar(26) PK | ULID |
| `tenant_id` | varchar(26) NOT NULL | 租户 |
| `asset_id` | varchar(26) NOT NULL | 关联 `xy_customer_asset.id` |
| `source_type` | varchar(32) NOT NULL | 来源：`youzan` |
| `source_config_id` | varchar(26) NOT NULL | 对应 `YouzanCredential.id` |
| `source_order_id` | varchar(128) NOT NULL | 外部订单号 |
| `order_status` | varchar(32) NOT NULL | 订单状态 |
| `total_amount` | decimal(12,2) NULL | 订单金额 |
| `pay_time` | timestamp NULL | 支付时间 |
| `payload_json` | text NULL | 扩展字段 |
| `created_time` | timestamp NOT NULL | |
| `updated_time` | timestamp NOT NULL | |

索引：`UNIQUE(tenant_id, source_type, source_config_id, source_order_id)`、`INDEX(tenant_id, asset_id)`

##### `xy_customer_tag_binding` / `xy_customer_tag_history`（现有表改造补充）

- `xy_customer_tag_binding`：列名 `user_id` 统一改为 `asset_id`，语义改为“客户资产主键”；唯一约束同步更新为 `UNIQUE(tenant_id, asset_id, tag_id)`。
- `xy_customer_tag_history`：保留 `actor_id` 作为“操作人”字段，不改为 `customer_id`，避免和被操作对象混淆；仅表名和实体前缀切换到 `customer`。
- `xy_customer_tag`：唯一键改为 `UNIQUE(tenant_id, source_type, code)`，避免企微/有赞标签同名同码时发生冲突；来源标签与核心标签的外部 ID 对应关系由 `xy_customer_tag_source_mapping` 维护。

#### 3.2.5 RAW payload 字段提取约定

| 来源 | 资源 | 路径 | 用途 |
| --- | --- | --- | --- |
| 企微 | 联系人 | `payload_json.external_contact.external_userid` | 对应 `external_userid` 主键语义校验 |
| 企微 | 联系人 | `payload_json.follow_user[0].remark` | 回填 `remark` |
| 企微 | 联系人 | `payload_json.external_contact.name` | 回填 `display_name` |
| 企微 | 联系人 | `payload_json.external_contact.mobile` | 回填 `mobile` |
| 企微 | 联系人 | `payload_json.external_contact.corp_name` | 回填 `company` |
| 企微 | 联系人 | `payload_json.external_contact.avatar` | 回填 `avatar` |
| 企微 | 联系人 | `payload_json.external_contact.gender` | 回填 `gender` |
| 企微 | 联系人 | `payload_json.external_contact.tag_id[]` | 读取用户身上标签 ID 列表 |
| 企微 | 标签 | `payload_json.tag_id` / `payload_json.group_id` | 生成标签组与标签关联 |
| 有赞 | 客户 | `payload_json.user.nick_name` | 回填 `display_name` |
| 有赞 | 客户 | `payload_json.user.mobile` | 回填 `mobile` |
| 有赞 | 客户 | `payload_json.user.email` | 回填 `email` |
| 有赞 | 客户 | `payload_json.user.labels[]` | 读取用户身上标签编码列表 |
| 有赞 | 标签 | `payload_json.id` / `payload_json.group_id` | 生成标签组与标签关联 |
| 有赞 | 订单 | `payload_json.tid` / `payload_json.buyer_open_id` | 订单融合与资产关联 |

- 若来源接口字段命名和上表不一致，以 Connector 层解析后的标准 JSON 结构为准；Connector 必须保证字段路径稳定，不能把第三方原始结构差异泄漏到融合层。

### 3.3 融合逻辑

#### 3.3.1 核心原则

- **手动触发**：融合通过 API 手动触发，不自动执行
- **确定性方案**：v1 不做自动跨源合并，跨源同人通过有赞 `external_userid` 建立关联
- **融合失败记录**：无法融合的数据写入 `xy_fusion_error_log`，等待人工处理
- **手动同步定义**：人工调用同步接口，将第三方数据写入 RAW；同步成功不代表已完成融合
- **手动回放定义**：手动回放指“对已落入 RAW 的记录重新执行融合逻辑”，不重新拉取第三方数据
- **幂等要求**：同一 `tenant_id + source_type + source_record_id` 的回放重复执行只能更新已有资产/订单/标签，不得产生重复资产或重复绑定

#### 3.3.2 客户融合流程

```
手动触发融合接口（指定 tenant_id + source_type + raw_record_id 或批量）
                    ↓
┌─────────────────────────────────────────────────────────────────┐
│ 步骤 1：查询 source_mapping                                      │
│         该来源用户是否已有映射？                                  │
│           ↓ 已有                              ↓ 没有            │
│   更新 xy_customer_asset               检查跨源关联              │
│   （字段合并）                                                   │
└─────────────────────────────────────────────────────────────────┘
                                              ↓
┌─────────────────────────────────────────────────────────────────┐
│ 步骤 2：跨源关联检查（仅有赞客户）                                 │
│         有赞客户的 external_userid 不为空？                       │
│           ↓ 是                              ↓ 否                │
│   查询企微 source_mapping              新建 xy_customer_asset    │
│   是否已有对应的 asset？                + 新建 source_mapping     │
│           ↓ 已有                                                │
│   复用企微的 asset                                               │
│   新建有赞 source_mapping 指向它                                  │
│   合并字段                                                       │
└─────────────────────────────────────────────────────────────────┘
```

**错误路径补充**：
- `external_userid_status in (PENDING, FAILED)`：记录 `FIELD_INVALID`，错误消息为“有赞客户关联企微 external_userid 未就绪”。
- 同一 `tenant_id + source_type + source_config_id + source_user_id` 已映射到多个 `asset_id`：记录 `MAPPING_CONFLICT`，拒绝继续融合。
- RAW 记录缺少主键字段（如企微 `external_userid`、有赞 `yz_open_id`）：记录 `FIELD_INVALID`。

#### 3.3.3 标签融合逻辑

**标签融合 = 决定是否同步"用户身上的标签"到资产数据表**

```
外部标签体系：
┌─────────────────────────────────────────────────────────────────┐
│ 企微：标签组 → 标签 → 用户打标                                    │
│ 有赞：标签组 → 标签 → 用户打标                                    │
└─────────────────────────────────────────────────────────────────┘
                    ↓
融合策略（v1）：
┌─────────────────────────────────────────────────────────────────┐
│ 1. 外部标签定义 → 创建/更新 xy_customer_tag                       │
│    - 并写入 xy_customer_tag_source_mapping                        │
│                                                                 │
│ 2. 用户身上的标签 → 写入 xy_customer_tag_binding                 │
│    - 前提：用户已融合到 xy_customer_asset                        │
│    - 标签已融合到 xy_customer_tag                                │
│                                                                 │
│ 3. 不做跨源标签人工归并                                           │
│    - v1 只维护“来源标签 -> 核心标签”的一对一直连映射              │
└─────────────────────────────────────────────────────────────────┘
```

**用户标签数据来源**：
- 企微：`payload_json.external_contact.tag_id[]`
- 有赞：`payload_json.user.labels[]`

**标签编码与唯一性规则**：
- 企微标签 `code = concat('wework:', source_tag_id)`。
- 有赞标签 `code = concat('youzan:', source_tag_id)`。
- 标签表唯一约束使用 `(tenant_id, source_type, code)`，不以名称去重。
- 标签定义融合和标签绑定回放是两个步骤：
  - `TagDefinitionFusionService`：`xy_raw_wework_tag` / `xy_raw_youzan_tag` -> `xy_customer_tag_group` / `xy_customer_tag` / `xy_customer_tag_source_mapping`
  - `TagBindingReplayService`：从 `xy_raw_wework_contact.payload_json.external_contact.tag_id[]`、`xy_raw_youzan_customer.payload_json.user.labels[]` 回放到 `xy_customer_tag_binding`
- 标签绑定写入 `xy_customer_tag_binding(asset_id, tag_id)`；若资产尚未融合，则写入 `xy_fusion_error_log`，`resource_type=tag`。
- 若标签定义不存在但用户身上引用了标签编码，则先记录 `FIELD_INVALID`，不隐式创建脏标签。
- 本期不做不同来源标签之间的人工归并，只做“来源标签 -> 核心标签”的直连映射。

#### 3.3.4 订单融合逻辑

```
手动触发订单融合
        ↓
┌─────────────────────────────────────────────────────────────────┐
│ 检查订单关联的用户是否已融合                                      │
│ （通过 yz_open_id 查询 source_mapping）                          │
│           ↓ 已融合                          ↓ 未融合            │
│   创建 xy_customer_order              记录到 xy_fusion_error_log │
│   关联 asset_id                       error_type=USER_NOT_FOUND  │
│                                       等待用户融合后重试          │
└─────────────────────────────────────────────────────────────────┘
```

#### 3.3.5 字段合并优先级

| 字段 | 优先策略 |
| --- | --- |
| `display_name` | 企微优先；若企微为空则取有赞；双方都有值时保留企微并把有赞值留在 `payload_json` |
| `mobile` | 优先保留当前核心资产已有值，其次企微，再次有赞 |
| `email` | 优先保留当前核心资产已有值，其次有赞 |
| `avatar` | 企微优先 |
| `gender` | 有值优先，冲突时取企微 |
| `company` | 企微优先；若企微为空且有赞存在公司字段则允许回填 |
| `remark` | 仅接受企微，空值不覆盖已有 remark |

- 任一字段若来源值为空字符串，按“无值”处理，不覆盖已有值。
- 字段冲突不写入错误表；仅在主键/映射/关联缺失时写入错误表。

### 3.4 人工同步与人工回放策略

#### 3.4.1 人工同步定义

- 第一版所有同步都由人工触发 API 发起，不要求自动调度。
- 同步成功的判定是 RAW 表落库成功且 `sync_status=SUCCESS`，不代表后续融合已执行。
- 同步接口按资源粒度拆分：企微联系人、企微标签、有赞客户、有赞 external_userid 补全、有赞标签、有赞订单。
- 企微联系人同步内部按“员工列表 -> 外部联系人列表 -> 联系人详情”三级执行；其中员工级和联系人详情级允许在 Java 进程内并行处理，但必须保留可观测的阶段日志。

#### 3.4.2 幂等与失败处理

- Upsert 模式：同一外部 ID 重复拉取时覆盖
- 拉取失败写回 `sync_status=FAILED` 和 `error_message`
- 第一版不做自动重试；重试由操作者人工再次调用同步接口完成

#### 3.4.3 手动回放与触发规则

- 手动回放输入为 `tenant_id + source_type + raw_record_id` 或批量 `raw_record_ids[]`。
- 手动回放只消费已存在的 RAW 记录，不负责补拉第三方数据。
- 第一版采用**分阶段人工触发**：标签定义融合、客户融合、标签绑定回放、订单融合分别由操作者显式调用。
- 若调用客户批量融合接口且 `includeTagBindings=true`，只允许在同一次客户融合成功后串行触发标签绑定回放；订单融合始终保持独立人工触发。
- 标签回放有两种触发方式：
  - 单独调用标签回放接口，回放指定客户 RAW 记录上的标签绑定；
  - 调用客户批量回放接口且 `includeTagBindings=true` 时，在客户融合成功后串行触发标签绑定回放。

### 3.5 API 契约

#### 3.5.1 人工同步与融合接口（新增）

| API | 方法 | 路径 | 说明 |
| --- | --- | --- | --- |
| 同步企微联系人到 RAW | POST | `/api/v1/raw-sync/wework/contact` | 人工触发企微联系人同步 |
| 同步企微标签到 RAW | POST | `/api/v1/raw-sync/wework/tag` | 人工触发企微标签同步 |
| 同步有赞客户到 RAW | POST | `/api/v1/raw-sync/youzan/customer` | 人工触发有赞客户同步 |
| 补全有赞 external_userid | POST | `/api/v1/raw-sync/youzan/customer/external-userid` | 人工触发有赞客户企微关联补全 |
| 同步有赞标签到 RAW | POST | `/api/v1/raw-sync/youzan/tag` | 人工触发有赞标签同步 |
| 同步有赞订单到 RAW | POST | `/api/v1/raw-sync/youzan/order` | 人工触发有赞订单同步 |
| 融合标签定义 | POST | `/api/v1/fusion/tag-definition` | 指定 RAW 标签记录触发标签定义融合 |
| 融合单个客户 | POST | `/api/v1/fusion/customer` | 指定 RAW 记录 ID 触发融合 |
| 批量融合客户 | POST | `/api/v1/fusion/customer/batch` | 批量融合 |
| 回放单个标签绑定 | POST | `/api/v1/fusion/tag-binding` | 指定客户 RAW 记录 ID 回放标签绑定 |
| 批量回放标签绑定 | POST | `/api/v1/fusion/tag-binding/batch` | 批量回放标签绑定 |
| 融合单个订单 | POST | `/api/v1/fusion/order` | 指定 RAW 记录 ID 触发融合 |
| 批量融合订单 | POST | `/api/v1/fusion/order/batch` | 批量融合 |
| 查询融合错误 | GET | `/api/v1/fusion/errors` | 分页查询错误记录 |
| 标记错误已处理 | PATCH | `/api/v1/fusion/errors/{id}/resolve` | 标记为已处理 |

**请求/响应约定**：

`POST /api/v1/raw-sync/wework/contact`

```json
{
  "configId": "01HWWCFG..."
}
```

响应：

```json
{
  "success": true,
  "writtenCount": 20,
  "failedCount": 0
}
```

`POST /api/v1/raw-sync/youzan/customer/external-userid`

```json
{
  "configId": "01HYZCFG...",
  "rawRecordIds": ["01H1", "01H2"]
}
```

响应：

```json
{
  "success": true,
  "successCount": 2,
  "failureCount": 0
}
```

`POST /api/v1/fusion/tag-definition`

```json
{
  "sourceType": "youzan",
  "rawRecordIds": ["01HT1", "01HT2"]
}
```

响应：

```json
{
  "successCount": 2,
  "failureCount": 0
}
```

`POST /api/v1/fusion/customer`

```json
{
  "sourceType": "wework",
  "rawRecordId": "01HXYZ...",
  "replayReason": "manual-fix"
}
```

响应：

```json
{
  "success": true,
  "assetId": "01HABC...",
  "mappingCreated": true,
  "mergedFields": ["display_name", "avatar"],
  "errorId": null
}
```

`POST /api/v1/fusion/customer/batch`

```json
{
  "sourceType": "youzan",
  "rawRecordIds": ["01H1", "01H2"],
  "stopOnError": false,
  "includeTagBindings": true
}
```

响应：

```json
{
  "successCount": 2,
  "failureCount": 0,
  "results": [
    {
      "rawRecordId": "01H1",
      "success": true,
      "assetId": "01HA"
    }
  ]
}
```

`POST /api/v1/fusion/tag-binding`

```json
{
  "sourceType": "wework",
  "rawRecordId": "01HTAG..."
}
```

响应：

```json
{
  "success": true,
  "bindingCount": 3,
  "errorId": null
}
```

`POST /api/v1/fusion/tag-binding/batch`

```json
{
  "sourceType": "youzan",
  "rawRecordIds": ["01HC1", "01HC2"],
  "stopOnError": false
}
```

响应：

```json
{
  "successCount": 2,
  "failureCount": 0,
  "results": [
    {
      "rawRecordId": "01HC1",
      "success": true,
      "bindingCount": 2
    }
  ]
}
```

`POST /api/v1/fusion/order`

```json
{
  "rawRecordId": "01HORDER..."
}
```

响应：

```json
{
  "success": true,
  "orderId": "01HORDERCORE...",
  "assetId": "01HASSET...",
  "errorId": null
}
```

`GET /api/v1/fusion/errors`

- 查询参数：`page`、`size`、`sourceType`、`resourceType`、`resolved`
- 返回字段：`id`、`sourceType`、`resourceType`、`rawRecordId`、`sourceRecordId`、`errorType`、`errorMessage`、`resolved`、`resolvedAt`

**错误码约定**：
- `FUSION_RAW_NOT_FOUND`：指定 RAW 记录不存在或不属于当前租户
- `FUSION_MAPPING_CONFLICT`：同一来源记录命中多个资产映射
- `FUSION_SOURCE_NOT_READY`：有赞 `external_userid_status` 未就绪
- `FUSION_TAG_DEFINITION_MISSING`：用户标签引用了不存在的标签定义
- `FUSION_ORDER_ASSET_MISSING`：订单对应客户尚未融合
- `RAW_SYNC_FAILED`：人工同步第三方数据到 RAW 失败

**接口错误码与错误表映射规则**：
- 接口错误码用于 controller 响应断言，`xy_fusion_error_log.error_type` 用于持久化分类。
- `FUSION_MAPPING_CONFLICT` -> `MAPPING_CONFLICT`
- `FUSION_TAG_DEFINITION_MISSING` / `FUSION_SOURCE_NOT_READY` / `FUSION_RAW_NOT_FOUND` / `FUSION_ORDER_ASSET_MISSING` -> `FIELD_INVALID` 或 `USER_NOT_FOUND`，具体以资源类型和失败根因为准。
- 若接口调用失败但未落库错误记录，必须在响应中明确 `errorId=null`，避免前端误认为已生成待处理记录。

#### 3.5.2 现有 API 改造

| 原路径 | 新路径 |
| --- | --- |
| `/api/v1/user-assets` | `/api/v1/customer-assets` |
| `/api/v1/user-tags` | `/api/v1/customer-tags` |
| `/api/v1/user-tag-groups` | `/api/v1/customer-tag-groups` |
| `/api/v1/user-tag-bindings` | `/api/v1/customer-tag-bindings` |

- 本次执行直接删除旧 `user-*` 路径，不提供双路由兼容。
- 前端、测试桩、接口文档必须在同一任务窗口内同步切换到 `customer-*` 路径。

### 3.6 安全与租户隔离

- 所有接口强制 `X-Tenant-Id` Header
- 所有 Repository 查询必须带 `tenant_id` 条件
- RAW 表和核心资产表均强制租户隔离
- `GET /api/v1/fusion/errors` 和 `PATCH /api/v1/fusion/errors/{id}/resolve` 必须按 `tenant_id` 过滤，禁止跨租户查看或关闭错误记录

## 4. 任务拆解

### 4.1 执行顺序与依赖

| 任务 | 依赖 | 完成标准 |
| --- | --- | --- |
| 任务 0：同步更新旧需求/旧技术文档 | 无 | 旧文档术语、范围、接口、表名全部切到 `customer-*`，并标注由本方案接管 |
| 任务 1：schema/DDL 落地 | 任务 0 | 新表、新索引、新约束和旧表替换全部可在目标环境落地 |
| 任务 2：现有代码重命名（userasset） | 任务 0、任务 1 | `userasset` 包及测试全部切到 `customerasset` |
| 任务 3：现有代码重命名（usertag） | 任务 0、任务 1 | `usertag` 包及测试全部切到 `customertag`，列名同步完成 |
| 任务 4：CustomerAsset 实体补字段 | 任务 2 | 新字段可通过实体、DTO、接口读写 |
| 任务 5：RAW 层 Entity/Repository | 任务 2、任务 3 | 5 张 RAW 表可读写，租户过滤生效 |
| 任务 6：映射层 Entity/Repository | 任务 5 | `CustomerAssetSourceMapping` 和 `CustomerTagSourceMapping` 唯一约束生效 |
| 任务 7：融合错误记录 Entity/Repository | 任务 5 | 错误日志 CRUD + 租户过滤生效 |
| 任务 8：企微人工同步接口 | 任务 5 | 企微联系人/标签可人工触发写入 RAW |
| 任务 9：有赞人工同步接口 | 任务 5 | 有赞客户/标签/订单可人工触发写入 RAW，external_userid 二次补全可运行 |
| 任务 10：CustomerOrder 模块落地 | 任务 2、任务 6 | `customerorder` 包完整可用 |
| 任务 11：融合服务实现 | 任务 4、任务 6、任务 7、任务 8、任务 9、任务 10 | 标签定义/客户/标签绑定/订单融合服务可执行且错误路径闭合 |
| 任务 12：融合接口实现 | 任务 11 | 人工同步、标签定义融合、客户融合、标签回放、订单融合、错误查询/关闭接口联调通过 |
| 任务 13：集成测试与自检 | 任务 12 | `apps/server` 相关测试和构建全部 0 退出 |

### 任务 0：同步更新旧需求/旧技术文档

- **范围**：
  - `docs/需求设计/用户资产系统需求文档.md`
  - `docs/需求设计/用户标签系统需求文档.md`
  - `docs/技术设计/用户资产系统技术方案.md`
  - `docs/技术设计/用户标签系统技术方案.md`
- **修改内容**：
  - 术语、API、表名统一切换为 `customer-*`
  - 删除“外部平台接入非目标”的旧边界
  - 标记本方案为当前生效方案，避免多份技术方案并存冲突
- **验证**：文档之间不存在 `xy_user_*`、`/api/v1/user-*` 的残留描述

### 任务 1：schema/DDL 落地

- **范围**：`apps/server` 数据模型对应的建表/改表实现
- **依赖**：任务 0
- **修改内容**：
  - 落地 5 张 RAW 表、2 张映射表、1 张错误表、1 张订单表
  - 落地 `xy_customer_asset`、`xy_customer_tag*` 的表名、列名、唯一约束、索引切换
  - 保证 schema 与本文档 `3.2.*` 完全一致
- **验收标准**：目标环境启动后表结构、索引、约束与文档一致，不存在残留 `xy_user_*` 表引用
- **验证**：schema 检查通过，相关测试可启动

### 任务 2：现有代码重命名（userasset → customerasset）

- **范围**：`com.xiaoyi.userasset` 包下所有文件
- **依赖**：任务 0、任务 1
- **修改内容**：
  - 包名：`userasset` → `customerasset`
  - 类名前缀：`UserAsset` → `CustomerAsset`（Entity/Controller/Service/Repository/DTO/Exception）
  - 表名：`xy_user_asset` → `xy_customer_asset`
  - API 路径：`/user-assets` → `/customer-assets`
- **验收标准**：`userasset` 关键字仅允许出现在版本记录或历史执行记录中
- **验证**：单元测试通过，API 功能正常

### 任务 3：现有代码重命名（usertag → customertag）

- **范围**：`com.xiaoyi.usertag` 包下所有文件
- **依赖**：任务 0、任务 1
- **修改内容**：
  - 包名：`usertag` → `customertag`
  - 类名前缀：`UserTag` → `CustomerTag`
  - 表名：`xy_user_tag*` → `xy_customer_tag*`
  - 列名：`user_id` → `asset_id`
  - 唯一约束：`(tenant_id, source_type, code)`
  - API 路径：`/user-tags` → `/customer-tags` 等
- **验收标准**：标签绑定和标签历史的实体字段语义与表结构一致
- **验证**：单元测试通过，API 功能正常

### 任务 4：CustomerAsset 实体新增字段

- **范围**：`CustomerAsset.java`
- **依赖**：任务 2
- **修改内容**：新增 `avatar`、`gender`、`company`、`remark` 字段
- **验证**：数据库表结构更新，API 支持新字段

### 任务 5：RAW 层 Entity/Repository（5 张表）

- **范围**：`com.xiaoyi.integration.staging`
- **依赖**：任务 2、任务 3
- **修改内容**：
  - 新增 `RawWeworkContact`、`RawWeworkTag`、`RawYouzanCustomer`、`RawYouzanTag`、`RawYouzanOrder` 实体
  - 新增对应 Repository（租户过滤）
- **验收标准**：每张表至少覆盖 1 个成功写入、1 个幂等覆盖、1 个手动失败重试场景
- **验证**：Entity 映射正确，Repository CRUD 正常

### 任务 6：映射层 Entity/Repository（2 张表）

- **范围**：`com.xiaoyi.integration.fusion`
- **依赖**：任务 5
- **修改内容**：新增 `CustomerAssetSourceMapping`、`CustomerTagSourceMapping` 实体和 Repository
- **验证**：CRUD 正常，唯一约束生效

### 任务 7：融合错误记录 Entity/Repository（1 张表）

- **范围**：`com.xiaoyi.integration.fusion`
- **依赖**：任务 5
- **修改内容**：新增 `FusionErrorLog` 实体和 Repository
- **验收标准**：支持按租户分页、按 `resolved` 过滤、按 `sourceType/resourceType` 过滤
- **验证**：CRUD 正常

### 任务 8：企微人工同步接口

- **范围**：`com.xiaoyi.wework`
- **依赖**：任务 5
- **修改内容**：
  - 新增联系人同步接口，写入 `xy_raw_wework_contact`
  - 新增标签同步接口，写入 `xy_raw_wework_tag`
- **实现约束**：接口必须显式传入企微配置 ID，并按租户校验配置归属
- **企微联系人同步约束**：
  - 必须先拉员工列表（`user.list`，根部门 `1` + `fetch_child=1`）
  - 再按员工 `userid` 拉 `externalcontact/list`
  - 再按 `external_userid` 拉详情并 Upsert 到 RAW
  - 员工级和详情级允许并行，但禁止使用默认线程池；必须输出阶段进度日志
- **验证**：人工调用接口成功，数据写入 RAW 表

### 任务 9：有赞人工同步接口

- **范围**：`com.xiaoyi.youzan`
- **依赖**：任务 5
- **修改内容**：
  - 新增客户同步接口，写入 `xy_raw_youzan_customer`
  - 新增标签同步接口，写入 `xy_raw_youzan_tag`
  - 新增订单同步接口，写入 `xy_raw_youzan_order`
  - 新增企微关联补全接口（二次调用）
- **实现约束**：客户主同步与 `external_userid` 补全接口拆开执行，均需显式传入有赞配置 ID
- **验证**：人工调用接口成功，数据写入 RAW 表

### 任务 10：CustomerOrder 模块落地

- **范围**：`com.xiaoyi.customerorder`
- **依赖**：任务 2、任务 6
- **修改内容**：
  - 新增 `CustomerOrder` Entity
  - 新增 `CustomerOrderRepository`
  - 新增 `CustomerOrderService`
  - 如需对外查询，新增订单 DTO 和查询接口
- **验收标准**：支持按 `tenant_id + asset_id` 查询订单，支持按 `source_type + source_order_id` 幂等写入
- **验证**：CRUD 正常

### 任务 11：融合服务实现

- **范围**：`com.xiaoyi.integration.fusion`
- **依赖**：任务 4、任务 6、任务 7、任务 8、任务 9、任务 10
- **修改内容**：
  - 新增 `CustomerFusionService`：RAW 客户 → CustomerAsset + SourceMapping
  - 新增 `OrderFusionService`：RAW 订单 → CustomerOrder（用户不存在时记录错误）
  - 新增 `TagDefinitionFusionService`：RAW 标签定义 → CustomerTag/TagGroup
  - 新增 `TagBindingReplayService`：客户 RAW 记录 -> CustomerTagBinding
- **验收标准**：覆盖成功融合、重复回放、字段合并、`MAPPING_CONFLICT`、订单缺资产、标签缺定义、标签绑定回放等路径
- **验证**：融合逻辑正确，错误记录正常

### 任务 12：融合接口实现

- **范围**：`com.xiaoyi.integration.fusion`
- **依赖**：任务 11
- **修改内容**：
  - 在 `com.xiaoyi.wework` / `com.xiaoyi.youzan` 各自暴露人工同步接口
  - 新增 `FusionController`
  - 实现标签定义融合接口
  - 实现客户单个/批量融合接口
  - 实现标签绑定单个/批量回放接口
  - 实现订单单个/批量融合接口
  - 实现错误查询/标记接口
- **验收标准**：请求/响应结构与 `3.5.1` 完全一致，错误码可被集成测试断言
- **验证**：API 功能正常

### 任务 13：集成测试

- **范围**：全链路
- **依赖**：任务 12
- **测试用例**：
  - 企微联系人人工同步（员工列表 -> 外部联系人列表 -> 详情）→ RAW → 手动融合 → CustomerAsset
  - 有赞客户人工同步 → RAW → 手动融合 → CustomerAsset
  - 企微/有赞标签人工同步 → RAW → 标签定义融合 → `xy_customer_tag_source_mapping`
  - 有赞客户与企微联系人跨源关联（通过 external_userid）
  - 有赞客户 `external_userid_status=PENDING` 时拒绝融合并记录错误
  - 企微/有赞标签定义融合成功，用户标签绑定成功
  - 单独调用标签绑定回放接口成功
  - 标签定义缺失时记录 `FUSION_TAG_DEFINITION_MISSING`
  - 订单融合时用户不存在 → 记录到错误表
  - 用户融合后重试订单融合 → 成功
  - 客户批量融合 `includeTagBindings=true` 时可串行完成标签绑定回放
  - 订单融合保持独立人工触发
  - 重复回放不产生重复资产/重复标签绑定/重复订单
  - 租户隔离验证

## 5. 测试策略

- 核心用例：
  - 企微联系人人工同步成功，写入 RAW 表
  - 有赞客户人工同步成功，写入 RAW 表
  - 有赞客户获取 external_userid 成功
  - 手动触发融合成功，CustomerAsset 创建
  - 跨源关联：有赞客户与企微联系人指向同一个 asset
  - 标签定义融合后写入 `xy_customer_tag_source_mapping`
  - 订单融合时用户不存在，记录到 FusionErrorLog
  - 融合错误查询和标记
  - Upsert 幂等性验证
  - 标签定义、标签绑定、标签缺定义错误路径验证
  - `MAPPING_CONFLICT` 冲突路径验证
  - `display_name` / `mobile` / `company` / `remark` 字段合并优先级验证
  - `external_userid_status=PENDING/FAILED/NOT_BINDING` 三种状态的客户融合验证
  - 跨租户访问被拒绝

- 模块级验证：
  - `apps/server`: `./gradlew test`
  - 如新增或改动 API 契约断言，需覆盖 controller + service + repository 三层
- 验收原则：所有命令必须 0 退出；失败先修文档/修实现，再继续执行

## 6. 风险与未决项

### 6.1 已决项

- [RESOLVED-1] RAW 层按来源系统分表 + Upsert 模式
- [RESOLVED-2] v1 不做自动跨源合并，跨源同人通过 external_userid 关联
- [RESOLVED-3] 融合手动触发，不自动执行
- [RESOLVED-4] 订单关联用户不存在时，记录到 FusionErrorLog，等待用户融合后重试
- [RESOLVED-5] 表命名统一使用 `xy_customer_*` 前缀
- [RESOLVED-6] 标签融合 = 同步外部标签定义 + 维护来源标签映射 + 同步用户身上的标签绑定
- [RESOLVED-7] 本方案采用替换式改造：不保留旧 API、旧表名、旧包名兼容层
- [RESOLVED-8] 本方案不做数据迁移，前提是执行环境允许重建或确认旧数据无需保留
- [RESOLVED-9] 手动回放仅针对 RAW → 核心资产的重新融合，不重拉第三方数据
- [RESOLVED-10] `xy_customer_tag_binding` 使用 `asset_id`，`xy_customer_tag_history` 保留 `actor_id`
- [RESOLVED-11] 第一版只做人工同步与人工融合，不建设自动同步运行态系统

### 6.2 风险项

- [RISK-1] 现有代码重命名影响范围大，需要充分测试
- [RISK-2] 旧文档、旧测试或脚本若残留 `user-*` 术语，会导致执行过程中认知分叉
- [RISK-3] 若执行前误判环境状态，在存在必须保留数据的环境直接替换式上线，会造成不可逆数据丢失
- [RISK-4] 第三方返回结构波动会影响 `payload_json` 解析，Connector 层需先做标准化
- [RISK-5] 第一版依赖人工同步和人工回放，操作顺序错误会导致 RAW 已落地但融合未完成，需要通过任务清单和接口命名降低误操作概率

### 6.3 未决项

当前版本无未决项。

## 7. 执行记录

| 日期 | 任务/变更 | 测试/验证 | 遗留/风险 |
| --- | --- | --- | --- |
| 2026-03-21 | 初始架构设计 | 文档自检 | 待代码落地 |
| 2026-03-21 | v1.5 补充现有代码修改点、任务拆解、融合错误记录表 | 文档自检 | 无 |
| 2026-03-21 | v1.6 补充替换式改造原则、同步改造矩阵、接口 schema、边界规则、任务依赖与质量整改 | 文档自检 | 执行前仍需确认环境允许无迁移替换 |
| 2026-03-21 | v1.7 补充标签回放接口、标签绑定职责拆分、接口错误码映射和 schema/DDL 落地任务 | 文档自检 + Oracle 复核 | 无 |
| 2026-03-21 | v1.8 收缩为手动闭环版最终方案，去除自动同步控制面，补充标签来源映射表与人工同步接口 | 文档自检 | 无 |
| 2026-03-21 | v1.9 清理自动重试残留表述，统一分阶段人工触发边界与接口归属 | 文档自检 + Oracle 复核结论回收 | 无 |

## 8. 版本记录

| 版本 | 日期 | 修改人 | 修改内容 |
| --- | --- | --- | --- |
| v1.0 | 2026-03-20 | OpenCode | 初始架构设计 |
| v1.5 | 2026-03-21 | Qoder | 补充现有代码修改点、任务拆解明细、融合错误记录表、手动融合接口、标签融合逻辑 |
| v1.6 | 2026-03-21 | OpenCode | 补充替换式改造原则、同步改造矩阵、接口 schema、手动回放定义、二次补全机制、边界与错误路径说明、任务依赖与验收标准 |
| v1.7 | 2026-03-21 | OpenCode | 补充标签绑定回放入口、标签定义/绑定职责拆分、schema/DDL 落地任务、错误码映射规则和最终执行闭环 |
| v1.8 | 2026-03-21 | OpenCode | 收缩为手动同步 + 手动融合的最终 v1，复用现有来源配置表，新增标签来源映射表并移除自动执行相关设计 |
| v1.9 | 2026-03-21 | OpenCode | 清理自动重试残留、统一 staged fusion 为分阶段人工触发，并明确人工同步接口归属 |
