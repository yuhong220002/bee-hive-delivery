# AI客服商品管理 CRUD 技术方案

## 1. 目标与需求对齐

- 对应需求文档：
  - `docs/需求设计/AI客服商品管理需求文档.md`
- 目标摘要：
  - 在现有商品 CRUD 基础上，为 `apps/web` `/ai-settings` 页面的商品管理模块补齐“商品图片上传 + 图片对象管理 + 图片 URL 并入商品 CRUD”的正式落地方案。
  - 采用"`dashboard` 直传 COS、`server` 签发无状态预签名 URL、商品保存时一步验证并绑定图片资产、服务启动加载 COS 配置表"的方式落地，保证密钥不暴露到浏览器，同时减少后端文件流量。
  - 保持现有 Micronaut + Micronaut Data + PostgreSQL 多租户基线，保证 `X-Tenant-Id` Header 隔离、统一返回、可审计、可测试。
  - 为后续商品多图、图片替换、图片清理、AI 推荐扩展和存储配置切换预留结构化扩展位。
- 非目标摘要：
  - 不实现有赞/ERP/企微商品同步。
  - 不实现商品推荐引擎或聊天消息投递。
  - 不实现历史商品图片数据回填。
  - 不实现 Bucket 资源本身的业务 CRUD。
  - 不实现图片编辑裁剪、水印、压缩转码、审核或 CDN 回源优化。
  - 不实现历史 mock 数据迁移与回填；仅保留现有字段兼容。

## 2. 现状与复用点

- 现有模块/服务：
  - `apps/web/src/views/modules/AiSettingsView.tsx` 已完成商品 CRUD 联调，但商品图片仍是手工输入 URL，不支持文件上传。
  - `apps/web/src/lib/aiProductService.ts` 当前 `photoUrl` 只接受 `http/https` 字符串，未提供文件上传接口。
  - `apps/server` 已具备统一多租户基类 `BaseModel`、租户上下文 `TenantContextAccessor`、统一响应 `ApiResponse<T>`、Flyway 迁移机制。
  - `apps/server` 已存在 `aiproduct` 商品模块，字段中已保留 `photo_url`，但尚未建立对象存储接入、上传凭证签发和图片资产管理。
  - 仓库已新增 `com.qcloud:cos_api:5.6.265` 依赖，可用于 COS SDK 接入。
- 可复用能力：
  - `BaseModel` 自动提供 `id`、`tenantId`、`createdTime`、`updatedTime`。
  - `@TenantFiltering` + Repository tenantId 条件查询。
  - `@ExecuteOn(TaskExecutors.BLOCKING)` 阻塞 I/O 控制器基线。
  - `ApiResponse.success/error` 统一返回结构。
  - `AuditService` 可复用到图片上传会话签发、上传确认、图片绑定、图片删除操作审计。
- 不复用原因（如适用）：
  - 当前仓库没有可复用的通用对象存储模块，需要新增 COS 配置加载、上传会话签发和图片资产管理。
  - 现有 `photo_url` 只是平面字符串字段，无法独立支撑图片资产状态、对象 key、清理任务和后续多图扩展。

## 3. 方案总览

- 一句话方案：
  - 在现有 `com.xiaoyi.aiproduct` 商品模块上，新增"商品图片资产表 + 复用 `xy_platform_config` 承载 COS 多条键值配置 + 服务启动加载配置 + `dashboard` 直传 COS + `server` 签发无状态预签名 URL + 商品保存时验证并绑定图片资产"的方案支撑正式商品图片上传。
- 影响面：
  - 新增 server 端 COS 配置聚合读取、上传会话、图片资产相关代码目录。
  - 新增 Flyway 表结构迁移，涉及图片资产表、商品表字段扩展；存储配置复用现有 `xy_platform_config`。
  - `apps/web` 商品编辑弹窗需要从“手输 URL”改为“上传图片 + 预览 + 删除/替换”。
  - 商品 CRUD 和图片上传确认之间要形成显式绑定流程。
- 关键取舍：
  - 取舍 1：选择前端直传 COS，而不是文件先经 `server` 转发，原因是图片上传属于大流量 I/O，直传更省带宽和线程占用。
  - 取舍 2：浏览器不能直接持有长期 `SecretId/SecretKey`，因此必须由 `server` 基于配置表签发短期上传会话；“前端直传”不等于“前端直连长期密钥”。
  - 取舍 3：保留商品表 `photo_url` 作为兼容读取字段，同时新增 `photo_asset_id` 绑定图片资产，避免未来只能靠 URL 反查对象。
  - 取舍 4：图片能力采用“资产表 + 业务表引用”，而不是只在商品表存一个 URL；否则无法可靠处理删除、替换、垃圾文件清理和审计。
- 取舍 5：按当前决策，COS 需要的 `bucket / region / domain / secretId / secretKey / basePath` 等信息不新建专表，直接复用 `xy_platform_config` 按多条键值配置存储，由服务启动时加载；密钥值按明文配置项存储，但必须在风险项中明确这是高风险方案。

### 3.1 备选方案

- 方案 A（已选定，推荐执行；v3.0 已改为无状态方案）：
  - 复用 `xy_platform_config` 存储 COS 多条键值配置，并新增图片资产表。
  - `server` 启动时加载有效 COS 配置到内存缓存。
  - `dashboard` 调 `server` 获取无状态预签名 URL，再直传 COS。
  - 商品创建/更新时，前端提交 `imageObjectKey`；`server` 在同一事务内校验 COS 对象存在性 → 创建 asset(BOUND) → 绑定商品。
  - 不再维护服务端内存 session，不再需要独立的 confirm / cancel 接口。
- 方案 B（不推荐）：
  - 配置表仍存 COS 配置并启动加载。
  - `dashboard` 获取上传会话后直传 COS。
  - 不建图片资产表，只把最终 `photoUrl` 回填到商品表。
  - 问题：无法追踪对象 key、无法区分已上传未绑定文件、无法稳定做删除和清理。

### 3.2 推荐结论

- 采用方案 A。
- 推荐理由：
  - 能真正把“图片上传”纳入系统管理，而不是只多了一个 URL 字段。
  - 与现有商品 CRUD 可平滑兼容，不要求历史图片回填。
  - 后续若扩展商品多图、主图/详情图、图片清理任务，结构不需要推倒重来。

## 4. 详细设计

### 4.1 模块/服务边界

- 模块列表与职责：
  - `com.xiaoyi.aiproduct.controller.AiProductController`
    - 保留现有列表、详情、创建、更新、删除接口。
    - 创建/更新请求新增 `photoAssetId` 字段，内部负责把图片资产绑定到商品。
  - `com.xiaoyi.aiproduct.controller.AiProductImportController`
    - 保留导入接口。
    - 导入阶段图片字段仍只接受 URL，不纳入本轮上传链路。
  - `com.xiaoyi.aiproduct.service.AiProductService`
    - 商品业务逻辑主入口，处理参数校验、租户隔离、唯一性检查、图片资产绑定与解绑。
  - `com.xiaoyi.aiproduct.service.AiProductImportService`
    - 导入文件解析、行级校验、批量入库。
  - `com.xiaoyi.asset.controller.ProductImageUploadController`
    - 提供无状态预签名 URL 签发接口（仅一个端点）。
  - `com.xiaoyi.asset.service.ProductImageUploadService`
    - 负责生成对象 key、签发预签名 URL（无状态，不存内存 session）、校验 COS 对象存在性与租户归属、落图片资产表。
  - `com.xiaoyi.asset.service.CosStorageService`
    - 负责基于 COS SDK 生成上传策略/签名、校验对象是否存在、执行对象删除。
  - `com.xiaoyi.asset.service.StorageConfigService`
    - 负责服务启动时从 `xy_platform_config` 聚合加载 COS 配置并维护内存缓存。
  - `com.xiaoyi.platformconfig.repository.PlatformConfigRepository`
    - 读取 `AI_PRODUCT_IMAGE` 模块下的 COS 配置项。
  - `com.xiaoyi.asset.repository.ProductImageAssetRepository`
    - 读写图片资产。
  - `com.xiaoyi.asset.entity.ProductImageAsset`
    - 商品图片资产实体。
  - `com.xiaoyi.asset.dto.*`
    - 上传会话、上传确认、图片响应 DTO。
- 职责边界：
  - Controller 仅处理 HTTP 契约、状态码与响应包装。
  - `AiProductService` 只负责商品业务，不直接处理 COS SDK 细节。
  - `ProductImageUploadService` 负责图片上传会话与资产状态，不直接修改商品主数据。
  - `StorageConfigService` 只负责从 `xy_platform_config` 聚合加载配置和读缓存，不暴露密钥到前端。
  - Repository 只暴露带 tenantId 条件的方法，禁止无租户条件访问。

### 4.2 上传链路与交互流程

- 流程总览（v3.0 无状态方案）：
  1. `dashboard` 打开商品编辑弹窗，点击上传图片。
  2. 前端调用 `POST /api/admin/v1/ai-products/images/presign`，提交文件名、MIME 类型、文件大小。
  3. `server` 从配置缓存中取当前租户 COS 配置，校验 MIME 和大小，生成 `objectKey` + 预签名 PUT URL，直接返回。服务端不存储任何 session；Presigned URL 本身就是密码学签名的、有时限的、scope 锁定的授权令牌。
  4. `dashboard` 使用返回的预签名 URL 直传文件到 COS。
  5. 上传成功后，前端本地 blob URL 预览图片，并缓存 `objectKey` + `originalFilename`。
  6. 用户点击保存商品时，前端在商品创建/更新请求中提交 `imageObjectKey` + `imageOriginalFilename`。
  7. `server` 在同一事务内：
     - 校验 `objectKey` 前缀属于当前租户
     - HEAD 请求验证 COS 对象存在，获取实际 size / contentType
     - 校验 size 和 MIME 合法
     - 创建 `ProductImageAsset`（状态直接为 `BOUND`）
     - 商品表写入 `photo_asset_id` + `photo_url`
  8. 若更新商品时旧图被替换，同步删除旧 COS 对象并标记旧 asset 为 `DELETED`。
- 为什么不需要独立的 confirm 接口：
  - Presigned URL 已经锁定了 objectKey、Content-Type 和有效期，前端无法上传到其它 key 或用其它类型。
  - 商品保存时 server 通过 HEAD 请求对 COS 做权威校验，与单独 confirm 的校验内容完全相同。
  - 合并后减少一次网络往返，前端状态从三层简化为两层，服务端完全无状态。
- 为什么不需要 cancel 接口：
  - 用户上传后不保存商品，产生的孤儿文件留在 COS `draft/` 路径下。
  - 通过定时清理任务扫描 `draft/` 路径下超时对象（例如超过 24h），比维护内存 session + cancel API 简单得多。
- 为什么移除服务端内存 session：
  - 原方案使用 `ConcurrentHashMap` 维护上传会话，存在以下问题：
  - 内存泄漏风险：无 TTL 淘汰机制，过期 session 不会主动清除。
  - 单实例绑定：无法跨实例共享，多实例部署时会失败。
  - 重启丢失：服务重启后所有进行中的 session 丢失。
  - session 的所有校验内容（objectKey、contentType、fileSize）在 confirm 时均已通过 COS metadata 做了权威校验，session 提供的是“虚假安全感”。

### 4.3 数据模型与迁移

- 表设计：
  - 现有商品表：`xy_ai_product`
    - 保留字段：
      - `photo_url varchar(1000) null`
    - 新增字段：
      - `photo_asset_id varchar(26) null`
        - 关联图片资产 ID
  - 复用平台配置表：`xy_platform_config`
    - 使用方式：
      - `module_code = AI_PRODUCT_IMAGE`
      - 通过多条 `config_code` 存储 COS 配置
    - 建议配置项：
      - `COS_BUCKET`
      - `COS_REGION`
      - `COS_DOMAIN`
      - `COS_BASE_PATH`
      - `COS_SECRET_ID`
      - `COS_SECRET_KEY`
      - `COS_MAX_FILE_SIZE`
      - `COS_ALLOWED_MIME_TYPES`
    - 配置值类型：
      - 普通字符串直接存 `config_value`
      - `COS_ALLOWED_MIME_TYPES` 建议存 JSON 数组字符串
  - 新增图片资产表：`xy_product_image_asset`
    - 继承 `BaseModel` 字段：
      - `id`
      - `tenant_id`
      - `created_time`
      - `updated_time`
    - 业务字段：
      - `biz_type varchar(50) not null`
        - 固定值：`AI_PRODUCT_IMAGE`
      - `bucket varchar(100) not null`
      - `region varchar(50) not null`
      - `object_key varchar(500) not null`
      - `original_filename varchar(255) not null`
      - `mime_type varchar(100) not null`
      - `file_size bigint not null`
      - `etag varchar(128) null`
      - `access_url varchar(1000) not null`
      - `status varchar(30) not null`
        - `BOUND` / `DELETED` / `DELETE_FAILED`
      - `bound_product_id varchar(26) null`
      - `uploaded_by varchar(100) not null`
    - 唯一约束：
      - `uk_xy_product_image_asset_tenant_object_key (tenant_id, object_key)`
    - 索引：
      - `idx_xy_product_image_asset_tenant_status (tenant_id, status)`
      - `idx_xy_product_image_asset_tenant_bound_product (tenant_id, bound_product_id)`
- 字段映射口径：
  - 前端商品响应 `photo` -> 后端优先返回 `photoAsset.accessUrl`，若 `photoAssetId` 为空则回退 `photoUrl`
  - 前端商品请求 `photoAssetId` -> 后端 `photo_asset_id`
  - 前端商品请求 `photoUrl`：
    - 本轮上传链路落地后，创建/编辑商品不再接受任意外部 URL 输入作为主路径。
    - 导入接口仍保留 `photoUrl` 字段，仅用于批量导入已有 URL。
  - 前端 `pricing` -> 后端 `pricingAmount`
  - 前端 `priceRedline` -> 后端 `priceRedlineAmount`
  - 前端 `link` -> 后端 `productLink`
  - 前端 `creator` -> 后端 `creatorName`
  - 前端 `updatedAt` -> 后端 `updatedTime`
- 迁移步骤：
  - 新增 Flyway 脚本，为 `xy_ai_product` 增加 `photo_asset_id`。
  - 新增 `xy_product_image_asset` 表。
  - 在 `xy_platform_config` 中初始化当前租户的 `AI_PRODUCT_IMAGE` 模块配置项。
- 兼容策略：
  - 不做历史图片数据回填。
  - 旧商品若只有 `photo_url`，继续可读。
  - 新商品优先走 `photo_asset_id + photo_url` 双写。
  - 当商品替换图片时：
    - 新图绑定成功后更新 `photo_asset_id` 和 `photo_url`
    - 旧图资产转为 `DELETED`，并同步删除 COS 对象；若删除失败则记录失败并保留失败状态供后续处理。

### 4.4 Object Key 规划

- Key 规则：
  - `tenants/{tenantId}/ai-products/{productId-or-temp}/{yyyy}/{MM}/{assetId}-{sanitizedFilename}`
- 在商品未创建前上传时：
  - 使用 `draft/{uploadSessionId}` 占位：
  - `tenants/{tenantId}/ai-products/draft/{uploadSessionId}/{yyyy}/{MM}/{assetId}-{sanitizedFilename}`
- 约束：
  - 只允许写入 `base_path + tenantId` 前缀下。
  - 文件名只保留安全字符，非法字符统一替换为 `-`。
  - 不允许前端自定义完整 `object key`。

### 4.5 服务启动加载策略

- 启动时机：
  - `server` 启动完成后加载所有 `status=ACTIVE` 的 `AI_PRODUCT_IMAGE` 配置到内存缓存。
- 加载行为：
  - 读取 `xy_platform_config` 中 `module_code = AI_PRODUCT_IMAGE` 的所有配置项。
  - 读取 `COS_SECRET_ID`、`COS_SECRET_KEY` 明文配置值。
  - 组装 `tenantId -> storageConfig` 聚合对象映射。
  - 对缺失有效配置的租户，相关图片接口直接拒绝并返回明确错误。
- 刷新策略：
  - 首版采用“启动加载 + 手动刷新接口/重启服务”。
  - 不在本轮实现配置热更新监听。
- 为什么不每次请求实时读配置表：
  - 上传签发接口会变成高频读库。
  - 每次解密密钥会增加延迟和复杂度。
  - 当前需求更适合稳定配置缓存。

### 4.6 API 契约

| API | 方法 | 路径 | 说明 |
| --- | --- | --- | --- |
| 商品列表 | `GET` | `/api/admin/v1/ai-products` | 返回当前租户商品列表 |
| 商品详情 | `GET` | `/api/admin/v1/ai-products/{productId}` | 返回单条商品 |
| 新建商品 | `POST` | `/api/admin/v1/ai-products` | 创建商品，支持绑定 `photoAssetId` |
| 更新商品 | `PUT` | `/api/admin/v1/ai-products/{productId}` | 更新商品，支持替换/移除图片 |
| 删除商品 | `DELETE` | `/api/admin/v1/ai-products/{productId}` | 删除商品，可联动图片解绑与清理 |
| 批量导入 | `POST` | `/api/admin/v1/ai-products/import` | 导入 Excel/CSV 商品 |
| 申请预签名 URL | `POST` | `/api/admin/v1/ai-products/images/presign` | 获取前端直传 COS 所需的无状态预签名 URL |

- 建议请求 DTO：
  - `CreateAiProductRequest`
    - `String name`
    - `String description`
    - `String imageObjectKey`
    - `String imageOriginalFilename`
    - `String photoUrl`（仅导入链路保留）
    - `BigDecimal pricingAmount`
    - `BigDecimal priceRedlineAmount`
    - `String productLink`
    - `List<String> triggerKeywords`
  - `UpdateAiProductRequest`
    - `String name`
    - `String description`
    - `String photoAssetId`（保持已有图片时传）
    - `String imageObjectKey`（新上传图片时传）
    - `String imageOriginalFilename`（新上传图片时传）
    - `BigDecimal pricingAmount`
    - `BigDecimal priceRedlineAmount`
    - `String productLink`
    - `List<String> triggerKeywords`
  - `CreateProductImagePresignRequest`
    - `String filename`
    - `String contentType`
    - `Long fileSize`
- 建议响应 DTO：
  - `AiProductResponse`
    - `String id`
    - `String photo`
    - `String photoAssetId`
    - `String name`
    - `String description`
    - `String pricing`
    - `String priceRedline`
    - `String creator`
    - `String updatedAt`
    - `String link`
    - `List<String> triggerKeywords`
    - `String status`
    - `String source`
  - `ProductImagePresignResponse`
    - `String objectKey`
    - `String uploadUrl`
    - `Map<String, String> headers`
    - `Long expireAt`
    - `Long maxFileSize`
  - `ProductImageAssetResponse`
    - `String assetId`
    - `String url`
    - `String objectKey`
    - `String status`
    - `String originalFilename`
  - 说明：
    - 为兼容当前前端，响应 DTO 保留 `photo/pricing/priceRedline/link/creator/updatedAt` 命名。
    - `photo` 返回最终可访问 URL。
    - `photoAssetId` 供前端提交商品保存时继续引用。
- 列表查询参数：
  - 首版可支持但前端暂不接入：
    - `keyword`
    - `status`
    - `page`
    - `size`
- 导入接口契约：
  - 请求：`multipart/form-data`，字段名 `file`
  - 响应：
    - `items: List<AiProductResponse>`
    - `summary: { totalRows, successRows, failedRows }`
    - `errors: List<{ rowNumber, field, message }>`

### 4.7 业务规则

- 创建/更新校验：
  - `name` 非空，长度 1-200。
  - `description` 非空，长度 1-2000。
  - `pricingAmount` > 0。
  - `priceRedlineAmount` > 0 且 `<= pricingAmount`。
  - `productLink` 必须是合法 `http/https` URL。
  - `triggerKeywords` 去空、去重、单项长度限制 50，总数限制 20。
  - `photoAssetId` 若传值，必须属于当前租户，且状态必须是 `BOUND`。
  - `imageObjectKey` 若传值，`server` 会在保存事务内 HEAD 校验 COS 对象存在性、前缀合法性、size/type 合规，并创建 BOUND asset。
- 唯一性：
  - 同租户下 `name + productLink` 唯一。
- 删除策略：
  - 商品首版仍为物理删除。
  - 商品删除时若已绑定图片资产：
    - 将资产状态置为 `DELETED`
    - 同步删除 COS 对象
    - 删除失败时记录失败原因与对象标识，便于后续补偿处理。
- 导入规则：
  - 支持 `xlsx/xls/csv`。
  - 表头映射兼容：
    - 照片 -> `photoUrl`
    - 商品名称 -> `name`
    - 商品介绍 -> `description`
    - 定价 -> `pricingAmount`
    - 价格红线 -> `priceRedlineAmount`
    - 商品链接 -> `productLink`
  - 模板中的“照片”列允许为空；若填写则按图片 URL 解析，不走本轮 COS 上传流程。
  - Excel 中价格若带 `¥`、空格、千分位逗号，服务端需清洗后再解析。
  - 导入数据落库时 `source='IMPORT'`，手工创建时 `source='MANUAL'`。
- 上传规则：
  - 只允许图片类型：`image/jpeg`、`image/png`、`image/webp`
  - 默认单文件上限：`5MB`
  - 预签名 URL 有效期：`5 分钟`
  - 前端上传成功后本地缓存 `objectKey`，商品保存时随表单提交；server 在保存事务内一步验证并绑定。
  - 上传未保存的孤儿文件通过定时清理任务处理，不需要前端主动 cancel。

### 4.8 dashboard 侧改造

- 商品编辑弹窗从"图片 URL 输入框"改为：
  - 上传按钮
  - 上传中状态（进度条）
  - 上传成功预览（本地 blob URL）
  - 删除/替换图片按钮
- 提交流程（v3.0 无状态）：
  - 用户上传图片 → 调 presign 接口获取 objectKey + uploadUrl → PUT 直传 COS → 本地预览
  - 保存商品时提交 `imageObjectKey` + `imageOriginalFilename`，server 在事务内验证并绑定
  - 若用户删除图片，则提交 `imageObjectKey = null` 且 `photoAssetId = null`
  - 若用户未修改图片，则仅提交已有 `photoAssetId`，不传 `imageObjectKey`
- 前端状态简化（从三层降为两层）：
  - 层 1：`persistedAssetId` + `persistedPreviewUrl`（已保存的商品图片）
  - 层 2：`localObjectKey` + `localPreviewUrl` + `localOriginalFilename`（本次上传的新图片）
  - 移除原有 `confirmedAssetId` / `confirmedPreviewUrl` / `pendingUpload` 等中间状态
- 前端不得保存或展示长期 COS 密钥。
- 前端上传失败时保留表单内容，不得自动关闭弹窗。

### 4.9 安全/权限/审计

- 鉴权方式：
  - Controller 类级别 `@Secured(SecurityRule.IS_AUTHENTICATED)`。
- 权限校验点：
  - 首版默认只要求已认证；若后续接入细粒度权限，可在 Service 增加可编辑校验。
  - 所有方法显式读取 `X-Tenant-Id` Header 或通过 `TenantContextAccessor` 获取当前租户。
  - 上传会话签发、确认、取消接口全部要求登录态。
  - `photoAssetId` 绑定商品前必须校验 `tenantId` 一致。
- 审计记录：
  - 新建、更新、删除、导入都需记录审计事件。
  - 上传会话签发、上传确认、上传取消、图片替换都需记录审计事件。
  - 审计内容建议包括：
    - `tenantId`
    - `productId`
    - `assetId`
    - `productName`
    - `action`
    - `operator`
    - `success`
    - `failureReason`

- 密钥安全口径：
  - 按当前决策，`secretId/secretKey` 存 `xy_platform_config`。
  - 配置项按明文值存储，不做密文列。
  - `server` 启动加载时直接读取到内存，不写日志、不返回前端。
  - 前端只拿到短期上传会话，不拿到长期密钥。

### 4.10 可靠性

- 幂等策略：
  - 创建接口不额外提供幂等键，依赖唯一约束避免重复写入。
  - 删除接口对不存在商品返回 404，不做静默成功。
  - 上传确认接口以 `uploadSessionId + objectKey` 保证幂等。
- 重试策略：
  - 不在服务端自动重试写操作。
  - 导入解析失败不重试，返回结构化错误。
  - 上传确认若 COS 临时校验失败，可允许前端手动重试一次确认接口。
- 降级/兜底：
  - 列表失败时前端保留原页面壳层与错误提示。
  - 导入失败时不写入任何商品记录。
  - 上传会话签发失败时，商品弹窗仍可继续编辑其他字段，但禁止提交包含新图片的保存。
  - COS 不可用时，商品 CRUD 主链路不应被上传接口拖死；图片上传功能单独报错。

### 4.11 可观测性

- 日志：
  - `list/create/update/delete/import` 的请求日志与结果日志。
  - `upload-session/confirm/cancel/delete-object` 的请求日志与结果日志。
  - 使用结构化日志，记录 `tenantId`、`productId`、`assetId`、`objectKey`、`action`、`durationMs`。
- 指标：
  - CRUD 调用次数和耗时。
  - 导入文件行数、失败率、平均耗时。
  - 上传会话签发次数、确认成功率、对象删除成功率、COS 调用耗时。
- 告警：
  - 导入接口持续 5xx。
  - 列表接口 5xx 异常率升高。
  - 上传确认接口 5xx 异常率升高。
  - COS 对象删除失败积压。

## 5. 上线策略

- 灰度/开关：
  - 前端商品图片上传按钮通过页面级开关控制。
  - 商品 CRUD 可先继续兼容 `photo_url` 读取，再逐步切换到 `photoAssetId` 提交。
  - 先发布 server 能力，再灰度打开 `dashboard` 上传入口。
- 回滚：
  - 回滚前端时，可恢复为“手工图片 URL”模式。
  - 回滚后端时，保留新增表，不做删表回滚。
  - 若上传链路异常，可仅关闭上传入口，商品 CRUD 继续使用已有 `photo_url` 展示。

## 6. 任务拆解（仅追加）

### 6.1 执行原则

- 本节任务拆解在现有商品 CRUD 已完成的前提下，只补图片上传和图片绑定能力。
- 每个任务必须有清晰输入、输出、边界、依赖和完成判定。
- 除非在任务中明确说明，否则任务不允许顺手扩展图片裁剪、多图画廊、CDN 优化、配置热更新等未纳入本期范围的能力。

### 6.2 详细任务清单

- [✓] 任务 T10：复用平台配置并实现 COS 配置启动加载能力
  - 目标：
    - 复用 `xy_platform_config` 并新增 `StorageConfigService`，启动时加载 `AI_PRODUCT_IMAGE` 模块下的 COS 配置。
  - 必做文件：
    - `apps/server/src/main/java/com/xiaoyi/asset/service/StorageConfigService.java`
    - 复用 `apps/server/src/main/java/com/xiaoyi/platformconfig/repository/PlatformConfigRepository.java`
  - 固定配置项：
    - `module_code = AI_PRODUCT_IMAGE`
    - `config_code = COS_BUCKET`
    - `config_code = COS_REGION`
    - `config_code = COS_DOMAIN`
    - `config_code = COS_BASE_PATH`
    - `config_code = COS_SECRET_ID`
    - `config_code = COS_SECRET_KEY`
    - `config_code = COS_MAX_FILE_SIZE`
    - `config_code = COS_ALLOWED_MIME_TYPES`
  - 实现步骤：
    1. 新增 `StorageConfigService`，定义内部聚合对象 `ProductImageCosConfig`。
    2. 在 `StorageConfigService` 中通过 `PlatformConfigRepository.findByTenantIdAndModuleCode(...)` 一次性读取指定租户配置。
    3. 将上述配置项聚合成只读配置对象。
    4. 对缺项、空值、非法数值、非法 JSON 做启动校验，失败时抛出明确异常。
    5. 提供 `getRequiredProductImageConfig(String tenantId)` 方法，供上传会话和删除对象逻辑复用。
    6. 日志中禁止打印 `COS_SECRET_ID`、`COS_SECRET_KEY`。
  - 输出：
    - 配置项清单、聚合读取逻辑、启动加载逻辑。
  - 实现边界：
    - 只支持 `TENCENT_COS`。
    - 密钥配置项按当前决策使用明文值存储，但实现时不得打印日志、不得返回前端。
    - 不新增新的平台配置 CRUD 接口；沿用现有平台配置能力录入初始化数据。
  - 完成判定：
    - `StorageConfigService` 单测覆盖：
      - 全量配置存在
      - 缺失配置项
      - `COS_MAX_FILE_SIZE` 非数字
      - `COS_ALLOWED_MIME_TYPES` 非法 JSON
    - `cd apps/server && ./gradlew test --tests '*StorageConfigService*'` 0 退出。

- [✓] 任务 T11：新增图片资产表与上传状态机
  - 目标：
    - 新增 `xy_product_image_asset` 与资产状态机。
  - 必做文件：
    - `apps/server/src/main/resources/db/migration/V20260411_01__add_ai_product_image_asset.sql`
    - `apps/server/src/main/java/com/xiaoyi/asset/entity/ProductImageAsset.java`
    - `apps/server/src/main/java/com/xiaoyi/asset/enums/ProductImageAssetStatus.java`
    - `apps/server/src/main/java/com/xiaoyi/asset/repository/ProductImageAssetRepository.java`
  - 表字段必须包含：
    - `id`
    - `tenant_id`
    - `created_time`
    - `updated_time`
    - `biz_type`
    - `bucket`
    - `region`
    - `object_key`
    - `original_filename`
    - `mime_type`
    - `file_size`
    - `etag`
    - `access_url`
    - `status`
    - `bound_product_id`
    - `uploaded_by`
    - `delete_failed_reason`
    - `delete_failed_time`
  - 状态枚举固定值：
    - `UPLOADING`
    - `UPLOADED`
    - `BOUND`
    - `DELETED`
    - `DELETE_FAILED`
    - `CANCELLED`
  - 实现步骤：
    1. 编写 migration，创建表、唯一约束、索引。
    2. 创建实体并显式 `@Column(name = ...)` 映射。
    3. 创建 Repository，至少提供：
       - `findByIdAndTenantId`
       - `findByTenantIdAndObjectKey`
       - `existsByTenantIdAndObjectKey`
       - `findByTenantIdAndBoundProductId`
    4. 明确状态流转只允许通过 Service 变更，不在 Controller 中直接拼状态串。
  - 输出：
    - 实体、Repository、状态枚举、基础服务。
  - 实现边界：
    - 只覆盖商品单图。
    - 不做多图表，不做图片版本历史。
  - 完成判定：
    - migration 可正常执行。
    - `cd apps/server && ./gradlew test --tests '*ProductImageAsset*'` 0 退出。

- [✓] 任务 T12：实现上传会话签发与上传确认接口
  - 目标：
    - 提供 `upload-session`、`confirm`、`cancel` 接口。
  - 必做文件：
    - `apps/server/src/main/java/com/xiaoyi/asset/controller/ProductImageUploadController.java`
    - `apps/server/src/main/java/com/xiaoyi/asset/service/ProductImageUploadService.java`
    - `apps/server/src/main/java/com/xiaoyi/asset/service/CosStorageService.java`
    - `apps/server/src/main/java/com/xiaoyi/asset/dto/CreateProductImageUploadSessionRequest.java`
    - `apps/server/src/main/java/com/xiaoyi/asset/dto/ProductImageUploadSessionResponse.java`
    - `apps/server/src/main/java/com/xiaoyi/asset/dto/ConfirmProductImageUploadRequest.java`
    - `apps/server/src/main/java/com/xiaoyi/asset/dto/ProductImageAssetResponse.java`
    - `apps/server/src/main/java/com/xiaoyi/asset/dto/CancelProductImageUploadRequest.java`
  - 固定路径：
    - `POST /api/admin/v1/ai-products/images/upload-session`
    - `POST /api/admin/v1/ai-products/images/confirm`
    - `POST /api/admin/v1/ai-products/images/cancel`
  - `upload-session` 固定输入：
    - `filename`
    - `contentType`
    - `fileSize`
  - `upload-session` 固定动作：
    1. 读取当前租户 COS 配置。
    2. 校验 `contentType` 命中允许列表。
    3. 校验 `fileSize <= COS_MAX_FILE_SIZE`。
    4. 生成唯一 `uploadSessionId` 和 `objectKey`。
    5. 返回前端上传所需字段，且不得返回长期密钥。
  - `confirm` 固定动作：
    1. 用 `StorageConfigService` 取当前租户配置。
    2. 用 `CosStorageService` 调 `HEAD Object` 校验对象存在。
    3. 校验 `objectKey` 位于当前租户前缀下。
    4. 写入或更新资产记录，状态改为 `UPLOADED`。
    5. 返回 `assetId`、`url`、`objectKey`、`status`。
  - `cancel` 固定动作：
    1. 只允许取消未绑定商品的上传对象。
    2. 调 `DELETE Object` 删除对象。
    3. 删除成功则记为 `CANCELLED`。
    4. 删除失败则记为 `DELETE_FAILED` 并记录失败原因。
  - 输出：
    - Controller、Service、DTO。
  - 实现边界：
    - 前端直传，文件流不经过 `server`。
    - 不允许把长期密钥返回给前端。
    - 不在本任务中实现批量取消和批量确认。
  - 完成判定：
    - `ProductImageUploadController` 覆盖 200/400/401/404。
    - `ProductImageUploadService` 覆盖签发、确认、取消、对象不存在、跨租户前缀非法。
    - `cd apps/server && ./gradlew test --tests '*ProductImageUpload*'` 0 退出。

- [✓] 任务 T13：改造商品 CRUD 图片字段
  - 目标：
    - 商品创建/编辑支持 `photoAssetId`，响应补充 `photoAssetId` 与最终 `photo` URL。
  - 必做文件：
    - `apps/server/src/main/resources/db/migration/V20260411_02__add_ai_product_photo_asset_id.sql`
    - `apps/server/src/main/java/com/xiaoyi/aiproduct/dto/CreateAiProductRequest.java`
    - `apps/server/src/main/java/com/xiaoyi/aiproduct/dto/UpdateAiProductRequest.java`
    - `apps/server/src/main/java/com/xiaoyi/aiproduct/dto/AiProductResponse.java`
    - `apps/server/src/main/java/com/xiaoyi/aiproduct/entity/AiProduct.java`
    - `apps/server/src/main/java/com/xiaoyi/aiproduct/service/AiProductService.java`
    - `apps/server/src/main/java/com/xiaoyi/aiproduct/controller/AiProductController.java`
  - 固定改造点：
    1. `CreateAiProductRequest`、`UpdateAiProductRequest` 改为接收 `photoAssetId`。
    2. `AiProductResponse` 新增 `photoAssetId`。
    3. 创建/编辑商品时，若传 `photoAssetId`：
       - 校验资产属于当前租户
       - 校验状态必须是 `UPLOADED` 或 `BOUND`
       - 商品表写入 `photo_asset_id`
       - 商品表 `photo_url` 写入资产 `access_url`
       - 资产状态更新为 `BOUND`
       - 资产 `bound_product_id` 写为商品 ID
    4. 删除商品时：
       - 删除商品记录
       - 若存在绑定资产，同步调用 `DELETE Object`
       - 删除成功置 `DELETED`
       - 删除失败置 `DELETE_FAILED` 并写失败原因
  - 明确兼容口径：
    - 商品列表/详情返回 `photo` 时优先返回资产 `access_url`。
    - 历史商品若 `photo_asset_id` 为空但 `photo_url` 不为空，继续可展示。
  - 输出：
    - 商品 DTO、Service、Controller 改造。
  - 实现边界：
    - 兼容已有 `photo_url` 存量读取。
    - 不做历史回填。
  - 完成判定：
    - `AiProductServiceTest` 覆盖：
      - 绑定合法资产成功
      - 绑定他租户资产失败
      - 绑定未确认资产失败
      - 删除商品时删图成功
      - 删除商品时删图失败并记录
    - `cd apps/server && ./gradlew test --tests 'com.xiaoyi.aiproduct.*'` 0 退出。

- [✓] 任务 T14：改造 dashboard 商品图片交互
  - 目标：
    - 将商品编辑弹窗从“输入 URL”改为“上传图片并绑定资产”。
  - 必做文件：
    - `apps/web/package.json`
    - `apps/web/src/lib/aiProductService.ts`
    - `apps/web/src/views/modules/AiSettingsView.tsx`
    - 如需要：`apps/web/src/lib/aiProductService.test.ts`
    - 如需要：`apps/web/src/views/modules/AiSettingsView.test.tsx`
  - 固定改造点：
    1. 安装 `cos-js-sdk-v5`。
    2. 在 `aiProductService.ts` 新增：
       - `createAiProductImageUploadSession`
       - `confirmAiProductImageUpload`
       - `cancelAiProductImageUpload`
    3. `AiProductForm` 去掉 `photoUrl`，改为 `photoAssetId`，本地状态单独保存预览 URL。
    4. `AiSettingsView.tsx` 将“图片URL输入框”改成：
       - 文件选择按钮
       - 上传中状态
       - 上传成功预览
       - 删除/替换按钮
    5. 上传流程固定顺序：
       - 先调 `upload-session`
       - 再调用 COS JS SDK 上传
       - 成功后调 `confirm`
       - 保存商品时提交 `photoAssetId`
    6. 用户关闭弹窗或删除未保存图片时调 `cancel`。
  - 输出：
    - 前端上传服务、弹窗交互、错误处理、预览展示。
  - 实现边界：
    - 只改 `/ai-settings` 商品管理模块。
    - 不改导入流程。
    - 不接图片压缩、裁剪、拖拽排序。
  - 完成判定：
    - `pnpm turbo run lint --filter=web`
    - `pnpm turbo run test --filter=web`
    - `pnpm turbo run build --filter=web`
    - 页面手工验证可完成“上传 -> 预览 -> 保存商品 -> 列表显示图片”。

- [\u2713] 任务 T15：补齐回归测试与清理策略
  - 目标：
    - 覆盖上传会话、图片绑定、替换、取消、删除商品后图片清理。
  - 输出：
    - server 测试、web 测试、文档回归记录。
  - 实现边界：
    - 图片删除采用同步删除 COS，对失败场景必须记录失败信息，不强依赖独立调度器。
  - 固定测试点：
    - server：
      - `StorageConfigServiceTest`
      - `ProductImageUploadServiceTest`
      - `ProductImageUploadControllerTest`
      - `AiProductServiceTest`
    - web：
      - 上传会话失败提示
      - COS 上传失败提示
      - `confirm` 失败提示
      - 删除未保存图片时调用 `cancel`
      - 保存后列表显示新图
  - 完成判定：
    - `cd apps/server && ./gradlew test`
    - `pnpm turbo run lint --filter=web`
    - `pnpm turbo run test --filter=web`
    - `pnpm turbo run build --filter=web`

### 6.5 v3.0 重构任务清单：无状态 Presigned URL 方案

- 重构背景：
  - T10-T15 已全部完成，但实现基于服务端内存 `ConcurrentHashMap` 维护上传 session，存在内存泄漏、单实例绑定、重启丢失、状态过度复杂等问题。
  - 现重构为完全无状态方案：Presigned URL 本身即授权令牌，商品保存时一步验证并绑定，移除 confirm/cancel 接口。
- 重构原则：
  - 每个任务必须有明确的输入、输出、边界、依赖和完成判定。
  - 任务按依赖顺序执行，每步完成后必须通过编译/测试验证。
  - 不得顺手扩展未纳入本期范围的能力。

- [x] 任务 R1：移除服务端内存 Session 与 Confirm/Cancel 接口
  - 目标：
    - Presigned URL 接口改为完全无状态，移除所有 session 相关代码，删除 confirm/cancel 接口和 DTO。
  - 必做文件：
    - `apps/server/src/main/java/com/xiaoyi/asset/service/ProductImageUploadService.java`
      - 删除 `sessionCache` 字段（`ConcurrentHashMap<String, UploadSession>`）
      - 删除 `UploadSession` record 定义
      - 删除 `requireSession()` 方法
      - 删除 `validateConfirmRequest()` 方法
      - 删除 `confirmUpload()` 方法
      - 删除 `cancelUpload()`、`cancelUploadSession()`、`cancelAssetUpload()` 方法
      - 将 `createUploadSession()` 重命名为 `generatePresignedUrl()`，移除 `sessionCache.put(...)` 行
      - 新增 `verifyAndCreateBoundAsset(String tenantId, String objectKey, String originalFilename, String productId, String operatorName)` 方法：
        1. 从 `StorageConfigService` 取配置
        2. 校验 `objectKey` 前缀属于当前租户：`objectKey.startsWith(basePath + "/" + tenantId + "/")`
        3. 调 `CosStorageService.getObjectMetadata(config, objectKey)` 验证对象存在
        4. 从 metadata 取 `contentLength`、`contentType`，校验 size <= maxFileSize、type 在 allowedMimeTypes 内
        5. 创建 `ProductImageAsset`：状态直接设为 `BOUND`，`boundProductId = productId`
        6. 调 `productImageAssetRepository.save(asset)` 并返回
    - `apps/server/src/main/java/com/xiaoyi/asset/controller/ProductImageUploadController.java`
      - 删除 `confirmUpload()` 方法
      - 删除 `cancelUpload()` 方法
      - 将 `@Post("/upload-session")` 改为 `@Post("/presign")`
      - 方法名改为 `generatePresignedUrl`
    - `apps/server/src/main/java/com/xiaoyi/asset/dto/ProductImageUploadSessionResponse.java`
      - 重命名为 `ProductImagePresignResponse.java`
      - 移除 `uploadSessionId` 字段
      - 移除 `bucket` 和 `region` 字段（前端不需要）
      - 保留 `objectKey`、`uploadUrl`、`headers`、`expireAt`、`maxFileSize`
    - 删除文件：
      - `apps/server/src/main/java/com/xiaoyi/asset/dto/ConfirmProductImageUploadRequest.java`
      - `apps/server/src/main/java/com/xiaoyi/asset/dto/CancelProductImageUploadRequest.java`
    - `apps/server/src/main/java/com/xiaoyi/asset/dto/CreateProductImageUploadSessionRequest.java`
      - 重命名为 `CreateProductImagePresignRequest.java`（字段不变）
  - 依赖：无（此任务是重构起点）
  - 完成判定：
    - `cd apps/server && ./gradlew compileJava` 0 退出
    - 代码中不再存在 `sessionCache`、`UploadSession`、`confirmUpload`、`cancelUpload` 的引用

- [x] 任务 R2：简化资产状态机
  - 目标：
    - 移除 `UPLOADING` 和 `CANCELLED` 状态，仅保留 `BOUND`、`DELETED`、`DELETE_FAILED`。
  - 必做文件：
    - `apps/server/src/main/java/com/xiaoyi/asset/enums/ProductImageAssetStatus.java`
      - 删除 `UPLOADING`、`UPLOADED`、`CANCELLED`
      - 保留 `BOUND`、`DELETED`、`DELETE_FAILED`
    - `apps/server/src/main/java/com/xiaoyi/asset/entity/ProductImageAsset.java`
      - 默认状态从 `UPLOADING` 改为不设默认值（由 Service 显式设置）
    - `apps/server/src/main/java/com/xiaoyi/asset/service/ProductImageUploadService.java`
      - `bindAssetToProduct()` 中状态校验从 `UPLOADED 或 BOUND` 改为仅校验 `BOUND`
      - 新增的 `verifyAndCreateBoundAsset()` 直接创建 `BOUND` 状态
  - 依赖：R1 完成
  - 完成判定：
    - `cd apps/server && ./gradlew compileJava` 0 退出
    - 代码中不再引用 `UPLOADING`、`UPLOADED`、`CANCELLED`

- [x] 任务 R3：改造商品 CRUD 图片字段为 objectKey 提交
  - 目标：
    - 商品创建/更新时前端提交 `imageObjectKey`，server 在保存事务内验证并绑定。
  - 必做文件：
    - `apps/server/src/main/java/com/xiaoyi/aiproduct/dto/CreateAiProductRequest.java`
      - 移除 `photoAssetId` 字段
      - 新增 `@Size(max = 500) String imageObjectKey`
      - 新增 `@Size(max = 255) String imageOriginalFilename`
      - 保留 `photoUrl`（导入链路依然需要）
    - `apps/server/src/main/java/com/xiaoyi/aiproduct/dto/UpdateAiProductRequest.java`
      - 保留 `@Size(max = 26) String photoAssetId`（标识“保持已有图片”）
      - 新增 `@Size(max = 500) String imageObjectKey`（标识“替换为新上传图片”）
      - 新增 `@Size(max = 255) String imageOriginalFilename`
    - `apps/server/src/main/java/com/xiaoyi/aiproduct/service/AiProductService.java`
      - `createInternal()` 改造：
        - 若 `imageObjectKey != null`：调 `productImageUploadService.verifyAndCreateBoundAsset(tenantId, imageObjectKey, imageOriginalFilename, productId, operatorName)` → 设 product.photoAssetId + product.photoUrl
        - 若 `imageObjectKey == null`：photoAssetId = null，photoUrl 取 resolveCreatePhotoUrl 逻辑（导入仍用 photoUrl）
      - `update()` 改造：
        - 若 `imageObjectKey != null`（新上传）：verifyAndCreateBoundAsset → 更新字段 → 删旧 asset
        - 若 `photoAssetId != null` 且 `imageObjectKey == null`（保持不变）：不动
        - 若两者均为 null（移除图片）：清空字段 → 删旧 asset
      - 删除 `resolveCreatePhotoUrl()` 中对手动创建的拒绝逻辑（不再需要，因为手动创建现在用 imageObjectKey）
      - 删除 `normalizePhotoAssetId()` 的调用点中与旧流程不兼容的部分
  - 图片判断逻辑边界明确：
    - Create：`imageObjectKey` 有值 → 新图；否则无图（导入链路用 photoUrl 残留逻辑）
    - Update：`imageObjectKey` 有值 → 新图替换；`photoAssetId` 有值且无 objectKey → 保持；均 null → 删图
  - 依赖：R1 + R2 完成
  - 完成判定：
    - `cd apps/server && ./gradlew compileJava` 0 退出

- [x] 任务 R4：CosClient 单例化
  - 目标：
    - 避免每次请求 `new COSClient()` + `shutdown()` 的开销。
  - 必做文件：
    - `apps/server/src/main/java/com/xiaoyi/asset/service/CosStorageService.java`
      - 将 `createClient(config)` 改为基于 `secretId + region` 缓存 `COSClient` 实例
      - 或者更简单：改为 `@Singleton` 层级缓存一个 `ConcurrentHashMap<String, COSClient>`，key = `secretId + "|" + region`
      - 移除每个方法末尾的 `cosClient.shutdown()`
      - 可选：实现 `@PreDestroy` 关闭所有缓存的 client
  - 依赖：R1 完成（可与 R2/R3 并行）
  - 完成判定：
    - `cd apps/server && ./gradlew compileJava` 0 退出
    - 代码中不再存在 `cosClient.shutdown()` 调用

- [x] 任务 R5：更新 Server 全部受影响测试
  - 目标：
    - 所有受影响的测试文件通过编译和运行。
  - 必做文件：
    - `apps/server/src/test/java/com/xiaoyi/asset/ProductImageUploadServiceTest.java`
      - 重写：移除所有 session 相关测试（`createUploadSession` → `generatePresignedUrl`）
      - 移除 `confirmUpload` 和 `cancelUpload` 的测试
      - 新增 `verifyAndCreateBoundAsset` 测试：
        - 正常流程：对象存在、size/type 合法 → 返回 BOUND asset
        - objectKey 前缀不属于当前租户 → 报错
        - COS 对象不存在 → 报错
        - 文件大小超限 → 报错
        - MIME 类型不允许 → 报错
      - 保留 `bindAssetToProduct`、`markAssetDeleted` 相关测试（调整状态引用）
    - `apps/server/src/test/java/com/xiaoyi/asset/ProductImageUploadControllerTest.java`
      - 重写：移除 `confirmUpload` 和 `cancelUpload` 测试
      - 将 `createUploadSession` 测试改为 `generatePresignedUrl` 测试
      - 更新返回 DTO 类型为 `ProductImagePresignResponse`
    - `apps/server/src/test/java/com/xiaoyi/aiproduct/AiProductServiceTest.java`（如存在）
      - 补充 imageObjectKey 提交新图片的测试
      - 补充 photoAssetId 保持已有图片的测试
      - 补充两者均 null 移除图片的测试
      - 补充替换图片时旧 asset 被删除的测试
  - 依赖：R1 + R2 + R3 + R4 全部完成
  - 完成判定：
    - `cd apps/server && ./gradlew test --tests '*ProductImageUpload*'` 0 退出
    - `cd apps/server && ./gradlew test --tests 'com.xiaoyi.aiproduct.*'` 0 退出

- [x] 任务 R6：前端移除 confirm/cancel，简化上传状态与保存流程
  - 目标：
    - 前端上传流程从“三步（session → upload → confirm）”简化为“两步（presign → upload）”，图片验证合并到商品保存。
  - 必做文件：
    - `apps/web/src/lib/aiProductService.ts`
      - 删除 `confirmAiProductImageUpload()` 函数
      - 删除 `cancelAiProductImageUpload()` 函数
      - 将 `createAiProductImageUploadSession()` 重命名为 `getAiProductImagePresignUrl()`，路径改为 `/api/admin/v1/ai-products/images/presign`
      - 将 `AiProductImageUploadSession` 类型重命名为 `AiProductImagePresign`，移除 `uploadSessionId`、`bucket`、`region` 字段
      - 删除 `AiProductImageAsset` 类型（confirm 返回类型，不再需要）
      - `AiProductForm` 类型更新：
        - 移除 `photoAssetId`
        - 新增 `imageObjectKey?: string | null`
        - 新增 `imageOriginalFilename?: string | null`
      - `createAiProduct()` 和 `updateAiProduct()` 的 payload 更新为提交 `imageObjectKey` + `imageOriginalFilename` 而非 `photoAssetId`
    - `apps/web/src/views/modules/AiSettingsView.tsx`
      - `PendingProductImageUpload` 类型简化：
        - 移除 `uploadSessionId`、`etag`、`fileSize`、`contentType`
        - 保留 `objectKey`、`previewUrl`、`originalFilename`
      - `ProductDialogImageState` 简化：
        - 移除 `confirmedAssetId`、`confirmedPreviewUrl`
        - `pendingUpload` 重命名为 `localUpload`（含 `objectKey`、`previewUrl`、`originalFilename`）
      - `handleProductImageUpload` 简化：
        - 调 `getAiProductImagePresignUrl(file)` 获取 presign 信息
        - 调 `uploadAiProductImageToCos(presign, file, onProgress)` 直传
        - 上传成功后设置 `localUpload = { objectKey, previewUrl, originalFilename }`
        - 不再需要 confirm 步骤
      - `handleDialogSave` 简化：
        - 移除 `confirmAiProductImageUpload` 调用
        - 直接从 `localUpload.objectKey` / `localUpload.originalFilename` 构建 payload
        - 商品保存请求提交 `imageObjectKey` + `imageOriginalFilename`（新上传）或 `photoAssetId`（保持不变）
      - 移除 `cancelTransientProductImage` 函数及其所有调用点
      - 更新导入语句：移除 `confirmAiProductImageUpload`、`cancelAiProductImageUpload` 的 import
  - 图片状态判断逻辑边界：
    - 弹窗打开时：从商品数据初始化 `persistedAssetId` + `persistedPreviewUrl`
    - 用户上传新图：设置 `localUpload`，显示本地预览
    - 用户点击删除：清空 `persistedAssetId` + `localUpload`
    - 保存时：
      - `localUpload` 有值 → 提交 `imageObjectKey`
      - `persistedAssetId` 有值且无 `localUpload` → 提交 `photoAssetId`
      - 均无 → 提交 null（无图/删图）
  - 依赖：R1-R3 完成（server 端接口已变更）
  - 完成判定：
    - `pnpm turbo run lint --filter=web` 0 退出
    - `pnpm turbo run build --filter=web` 0 退出
    - 代码中不再存在 `confirmAiProductImageUpload`、`cancelAiProductImageUpload`、`uploadSessionId` 的引用

- [x] 任务 R7：更新前端测试
  - 目标：
    - 所有受影响的前端测试文件通过。
  - 必做文件：
    - `apps/web/src/lib/aiProductService.test.ts`
      - 移除对已删除函数的 mock 和引用
    - `apps/web/src/views/modules/AiSettingsView.test.tsx`
      - 更新 mock：移除 `confirmAiProductImageUpload`、`cancelAiProductImageUpload` 的 mock
      - 确保现有导入测试仍通过
  - 依赖：R6 完成
  - 完成判定：
    - `pnpm turbo run test --filter=web` 0 退出

- [x] 任务 R8：全链路回归验证
  - 目标：
    - 确认 server + web 全量测试通过，文档与代码同步。
  - 固定验证命令：
    - `cd apps/server && ./gradlew test`
    - `pnpm turbo run lint --filter=web`
    - `pnpm turbo run test --filter=web`
    - `pnpm turbo run build --filter=web`
  - 回写任务状态：
    - R1-R7 状态全部改为 `[\u2713]`
    - 追加执行记录到 Section 9
  - 依赖：R5 + R7 完成
  - 完成判定：
    - 上述四条命令全部 0 退出
    - 文档中 R1-R8 全部标记为 `[\u2713]`

### 6.6 重构推荐执行顺序

1. R1 移除内存 Session + Confirm/Cancel 接口
2. R2 简化资产状态机
3. R3 商品 CRUD 图片字段改造
4. R4 CosClient 单例化（可与 R2/R3 并行）
5. R5 Server 测试更新
6. R6 前端上传交互简化
7. R7 前端测试更新
8. R8 全链路回归验证

1. T10 平台配置聚合与启动加载
2. T11 图片资产表与状态机
3. T12 上传会话与确认接口
4. T13 商品 CRUD 图片字段改造
5. T14 dashboard 上传交互改造
6. T15 回归测试与清理策略

### 6.4 任务完成口径

- T10-T15 完成，才算“商品图片上传正式可交付”。
- 若仅完成上传但未完成商品绑定与测试，不得视为完成。
- 若仅完成 server 未完成 dashboard 联调，只能视为后端能力就绪，不算业务功能完成。

## 7. 测试策略与用例

- 最小测试集：
  - 上传会话签发成功。
  - 上传确认成功并生成图片资产。
  - 创建商品并绑定图片成功。
  - 更新商品并替换图片成功。
  - 删除商品并触发图片清理成功。
- 关键边界用例：
  - 上传文件大小超限失败。
  - 非法 MIME 类型失败。
  - 非当前租户 `photoAssetId` 绑定失败。
  - 未确认上传的资产不能绑定商品。
  - 商品替换图片后旧图转入待删除状态。
  - 导入文件含非法行时整批失败。
- 并发/上下文传播：
  - Repository 查询必须按租户过滤。
  - Service 通过 `TenantContextAccessor` 获取租户，不允许从请求体取租户。
  - 同一上传会话重复确认必须幂等拒绝或返回同一结果。
- 审计/安全：
  - 验证未认证访问被拒绝。
  - 验证跨租户无法读取或修改他租户商品。
  - 验证前端拿不到长期 COS 密钥。
  - 验证审计日志写入成功或至少触发记录逻辑。
- 验证步骤：
  - 执行 `cd apps/server && ./gradlew test`
  - 执行 `pnpm turbo run lint --filter=web`
  - 执行 `pnpm turbo run test --filter=web`
  - 执行 `pnpm turbo run build --filter=web`
  - 关键 Controller 集成测试覆盖 200/400/404/409
  - 手工验证 `dashboard` 直传 COS 后商品详情和列表能正确回显图片

## 8. 风险与未决项

- [RISK]：你要求把 `secretId/secretKey` 以明文配置项放入 `xy_platform_config`，这明显高于环境变量或密文存储方案的泄露风险；数据库导出、误查库、备份扩散都会直接暴露长期密钥。
- [RISK]：启动加载模式下，配置表变更不会自动热生效；若运维误改 bucket 或密钥，需要刷新缓存或重启服务。
- [RISK]：若前端上传成功但未调用确认接口，会产生未确认对象；需要清理策略兜底。
- [RISK]：当前需求只做单图，后续若商品需要多图/详情图，接口与前端交互仍需扩展。
- [OPEN]：当前明文密钥方案仅按你的决策保留，若后续进入生产环境，是否回收为密文存储或环境变量注入，待后续安全治理确认。

## 9. 执行记录（文末，且仅追加）

| 日期 | 任务/变更 | 测试/验证 | 遗留/风险 |
| --- | --- | --- | --- |
| 2026-04-10 | 新增 AI 客服商品管理 CRUD 技术方案，明确 server 数据模型、API 契约、多租户与导入边界 | 对照前端页面字段、外部需求文档、server 现有架构完成文档校对 | 前端图片字段与服务端正式 URL 契约仍待对齐 |
| 2026-04-10 | 根据确认收敛方案：图片能力留空，删除保持物理删除 | 文档自检完成 | 前端图片输入仍需在实现阶段同步收敛 |
| 2026-04-10 | 修正图片字段定义：数据库保留 `photo_url`，但当前无上传功能且允许空值 | 文档自检完成 | 前端仍需从本地文件预览口径切换到 URL/空值口径 |
| 2026-04-10 | [TASK-T1-START] 开始新增商品主表迁移脚本 | 待执行 | 待确认表结构与唯一约束是否完全按文档落地 |
| 2026-04-10 | [TASK-T9-START] 开始前端商品管理真实接口联调 | `pnpm turbo run lint --filter=web`、`pnpm turbo run test --filter=web`、`pnpm turbo run build --filter=web` 通过 | 商品图片仅支持 URL/空值，不再允许 Base64 |
| 2026-04-10 | [TASK-T1-DONE] 完成迁移脚本与商品主表建模 | `cd apps/server && ./gradlew compileJava` 通过 | 无 |
| 2026-04-10 | [TASK-T2-DONE] 完成 `AiProduct` 实体与状态/来源枚举 | `cd apps/server && ./gradlew compileJava` 通过 | 无 |
| 2026-04-10 | [TASK-T3-DONE] 完成商品 Repository 与租户查询方法 | `cd apps/server && ./gradlew compileJava` 通过 | 搜索参数已预留，前端暂未接入 |
| 2026-04-10 | [TASK-T4-DONE] 完成商品 DTO、导入 DTO 与模块异常类 | `cd apps/server && ./gradlew compileJava` 通过 | 无 |
| 2026-04-10 | [TASK-T5-DONE] 完成 `AiProductService` 业务校验、审计与租户隔离实现 | `cd apps/server && ./gradlew test --tests 'com.xiaoyi.aiproduct.*'` 通过 | 创建人当前按现有后端口径使用租户/调用方基础信息，后续可再细化真实用户名 |
| 2026-04-10 | [TASK-T6-DONE] 完成商品 CRUD Controller | `cd apps/server && ./gradlew test --tests 'com.xiaoyi.aiproduct.*'` 通过 | 无 |
| 2026-04-10 | [TASK-T7-DONE] 完成 Excel/CSV 导入解析与导入接口 | `cd apps/server && ./gradlew test --tests 'com.xiaoyi.aiproduct.*'` 通过 | 当前导入错误响应已结构化返回，前端可直接消费 |
| 2026-04-10 | [TASK-T8-START] 开始补齐并执行 server 全量测试 | `cd apps/server && ./gradlew test --tests 'com.xiaoyi.aiproduct.*'` 通过；`cd apps/server && ./gradlew test` 失败 | 当前阻塞为现有全量测试基础设施 `EOFException`，失败不集中于商品模块断言 |
| 2026-04-10 | [TASK-T9-DONE] 完成 `/ai-settings` 商品管理真实接口联调 | `pnpm turbo run lint --filter=web`、`pnpm turbo run test --filter=web`、`pnpm turbo run build --filter=web` 通过 | 无 |
| 2026-04-10 | [TASK-T9-DONE] 完成前端商品管理从 mock 切换到真实 API | `pnpm turbo run lint --filter=web`、`pnpm turbo run test --filter=web`、`pnpm turbo run build --filter=web` 通过 | 暂无 |
| 2026-04-10 | [TASK-T8-DONE] 完成商品模块测试补齐与 server 全量回归验证 | `cd apps/server && ./gradlew test` 通过；`pnpm install`、`pnpm turbo run lint --filter=web`、`pnpm turbo run test --filter=web`、`pnpm turbo run build --filter=web` 通过 | `photo_url` 仍无上传链路，按首版范围允许为空 |
| 2026-04-11 | [TASK-T10-START] 开始复用 `xy_platform_config` 实现商品图片 COS 配置启动加载 | 待执行 | 目标是按租户聚合 `AI_PRODUCT_IMAGE` 模块配置并缓存到内存 |
| 2026-04-11 | [TASK-T10-DONE] 完成 `StorageConfigService` 与配置聚合缓存实现 | `cd apps/server && ./gradlew test --tests '*StorageConfigServiceTest'` 通过 | 启动事件加载改为事务内查询，避免测试与实际启动时无会话上下文 |
| 2026-04-11 | [TASK-T11-START] 开始新增商品图片资产表、实体、Repository 与状态机 | 待执行 | 需要同时覆盖迁移脚本与状态枚举 |
| 2026-04-11 | [TASK-T11-DONE] 完成 `xy_product_image_asset` 迁移与资产模型落地 | `cd apps/server && ./gradlew compileJava` 通过 | 资产状态增加 `DELETE_FAILED` 以承接同步删图失败记录 |
| 2026-04-11 | [TASK-T12-START] 开始实现上传会话、确认、取消接口与 COS SDK 封装 | 待执行 | 目标覆盖会话签发、对象校验、取消未绑定图片 |
| 2026-04-11 | [TASK-T12-DONE] 完成图片上传会话链路与控制器测试 | `cd apps/server && ./gradlew test --tests '*ProductImageUpload*'` 通过 | `cancel` 同时支持 `uploadSessionId` 与 `assetId`，避免确认成功但商品保存失败后产生孤儿图 |
| 2026-04-11 | [TASK-T13-START] 开始改造商品 CRUD 图片字段与资产绑定流程 | 待执行 | 需要兼容历史 `photo_url` 读取并接入同步删图 |
| 2026-04-11 | [TASK-T13-DONE] 完成商品表 `photo_asset_id`、资产绑定与删图联动 | `cd apps/server && ./gradlew test --tests 'com.xiaoyi.aiproduct.*'` 通过 | 创建/编辑改为提交 `photoAssetId`，导入链路保留 `photoUrl` 内部使用 |
| 2026-04-11 | [TASK-T14-START] 开始改造 dashboard 商品图片上传交互 | 待执行 | 目标从 URL 输入改成前端直传 COS + 保存时绑定图片资产 |
| 2026-04-11 | [TASK-T14-DONE] 完成商品弹窗上传、预览、替换、删除交互与接口接线 | `pnpm add cos-js-sdk-v5`、`pnpm turbo run lint --filter=web`、`pnpm turbo run test --filter=web`、`pnpm turbo run build --filter=web` 通过 | 前端实际上传使用签名 URL 直传，新增依赖已纳入后续 COS JS SDK 扩展位 |
| 2026-04-11 | [TASK-T15-START] 开始执行 server/web 全链路回归与文档收口 | 待执行 | 需完成模块级验证并回写任务状态 |
| 2026-04-11 | [TASK-T15-DONE] 完成 server/web 全量验证与技术文档状态回写 | `cd apps/server && ./gradlew test`、`pnpm turbo run lint --filter=web`、`pnpm turbo run test --filter=web`、`pnpm turbo run build --filter=web` 通过 | T10-T15 已全部闭环，无新增未处理阻塞项 |
| 2026-04-11 | [REFACTOR-START] 图片上传方案重构为无状态 Presigned URL：移除内存 session、删除 confirm/cancel 接口、商品保存时一步验证并绑定 | 更新技术文档 Section 3/4.1/4.2/4.3/4.6/4.7/4.8，新增 R1-R8 重构任务清单 | 待执行 R1-R8 |
| 2026-04-11 | [REFACTOR-DONE] R1-R8 全部完成。R1 移除内存 session + confirm/cancel 接口；R2 状态机 6→3 种；R3 商品 CRUD 改 imageObjectKey 提交；R4 CosClient 单例化；R5 后端全量测试通过；R6 前端简化为两层状态 + presign→upload；R7 前端测试通过；R8 全链路 server test + web lint/test/build 全部 0 退出 | `cd apps/server && ./gradlew test --no-daemon` BUILD SUCCESSFUL、`pnpm turbo run lint --filter=web` 0 退出、`pnpm turbo run test --filter=web` 3 tests passed、`pnpm turbo run build --filter=web` built in 15.18s | review 评分 87/100；需修复项已当场修复（shutdown 日志 bug、blob URL 泄漏、文档 checkbox 回写）；暂不需要修复项见 review 明细 |
| 2026-04-10 | [REVIEW-FIX-DONE] 修复审核发现项：导入库内重复返回结构化 400、前端展示导入明细、创建人改为认证用户名、回收无关 Gradle 漂移 | `cd apps/server && ./gradlew test --tests 'com.xiaoyi.aiproduct.*'`、`cd apps/server && ./gradlew test`、`pnpm turbo run lint --filter=web`、`pnpm turbo run test --filter=web`、`pnpm turbo run build --filter=web` 通过 | 图片 URL 仍无上传链路；搜索/筛选 UI 仍待后续需求启用 |
| 2026-04-10 | [REVIEW-FIX-ROUND2-DONE] 修复复审尾项：service 创建人兜底改为系统标识、导入金额格式错误提示区分、空导入/缺表头显式失败，并补边界测试 | `cd apps/server && ./gradlew test --tests 'com.xiaoyi.aiproduct.*'`、`cd apps/server && ./gradlew test`、`pnpm turbo run lint --filter=web`、`pnpm turbo run test --filter=web`、`pnpm turbo run build --filter=web` 通过 | 图片 URL 仍无上传链路；搜索/筛选 UI 仍待后续需求启用 |
| 2026-04-10 | [REVIEW-FIX-ROUND3-DONE] 修复第三轮扣分项：收口损坏 Excel 解析异常为结构化 400、商品审计记录落操作人、补前端组件级多行错误展示测试与损坏工作簿测试 | `cd apps/server && ./gradlew test --tests 'com.xiaoyi.aiproduct.*'`、`cd apps/server && ./gradlew test`、`pnpm turbo run lint --filter=web`、`pnpm turbo run test --filter=web`、`pnpm turbo run build --filter=web` 通过 | 图片 URL 仍无上传链路；搜索/筛选 UI 仍待后续需求启用 |
| 2026-04-10 | 依据方案 A 重写商品图片技术方案：采用“配置表存 COS 信息、服务启动加载、dashboard 直传 COS、server 签发上传会话、图片资产表绑定商品”的实现路线 | 文档自检完成 | 需求文档仍保留“首版不支持图片上传”的旧表述，进入开发前需同步修订 |
| 2026-04-11 | 同步修正需求文档中的图片上传口径，关闭技术文档与需求文档不一致问题 | 文档自检完成 | 删除商品时图片同步删还是异步清理，仍待实现阶段确认 |
| 2026-04-11 | 根据最新决策收口图片删除与密钥存储方案：图片改为同步删除并记录失败，配置表密钥改为明文字段 | 文档自检完成 | 明文密钥方案风险已记录，若进入生产需额外安全治理 |
| 2026-04-11 | 收口存储配置模型：不新增 `xy_storage_config`，改为复用 `xy_platform_config` 并按多条键值配置承载 COS 信息 | 文档自检完成 | `AI_PRODUCT_IMAGE` 模块配置项清单需在实现前按初始化数据补齐 |
| 2026-04-11 | 将图片上传实施任务拆解细化到文件级、接口级、字段级和验证级，作为直接执行清单 | 文档自检完成 | 若后续接口字段名调整，需同步修改任务清单中的固定输入输出 |

## 10. 版本记录

| 版本 | 日期 | 修改人 | 修改内容 |
| --- | --- | --- | --- |
| v1.0 | 2026-04-10 | Codex | 新增 AI 客服商品管理 CRUD 技术方案 |
| v1.1 | 2026-04-10 | Codex | 根据确认收敛首版范围：移除图片存储方案，删除明确为物理删除 |
| v1.2 | 2026-04-10 | Codex | 修正图片口径：数据库保留图片 URL 字段，但首版无上传能力且允许为空 |
| v1.3 | 2026-04-10 | Codex | 同步任务执行结果：T1-T9 完成，补充最终验证结论与当前遗留风险 |
| v1.4 | 2026-04-10 | Codex | 根据审核结论修复导入错误契约、操作人显示与无关构建配置漂移，并补充回归测试记录 |
| v1.5 | 2026-04-10 | Codex | 根据复审结论补齐 service 创建人兜底、导入金额错误提示、空导入/缺表头校验与边界测试 |
| v1.6 | 2026-04-10 | Codex | 修复第三轮复审扣分项：损坏 Excel 异常收口、审计 operator 落库口径、前端组件级错误展示测试 |
| v1.7 | 2026-04-10 | Codex | 按方案 A 重写商品图片上传技术方案：配置表加载 COS、dashboard 直传、server 签发上传会话、图片资产表绑定商品 |
| v1.8 | 2026-04-11 | Codex | 同步修订需求文档后，收口图片上传相关文档不一致项 |
| v1.9 | 2026-04-11 | Codex | 根据最新决策改为图片同步删除并记录失败，配置表密钥字段改为明文存储 |
| v2.0 | 2026-04-11 | Codex | 存储配置改为复用 `xy_platform_config`，采用多条键值配置承载 COS 参数 |
| v2.1 | 2026-04-11 | Codex | 将实施任务拆解细化到文件级、接口级、字段级和验证级，作为直接执行清单 |
| v3.0 | 2026-04-11 | Qoder | 图片上传方案重构为无状态 Presigned URL：移除内存 session、删除 confirm/cancel 接口、商品保存时一步验证并绑定；新增 R1-R8 重构任务清单 |
| v3.1 | 2026-04-11 | Qoder | R1-R8 全部执行完成，回写任务状态为 [x]，追加执行记录；review 修复 shutdown 日志 bug 和 blob URL 泄漏 |
