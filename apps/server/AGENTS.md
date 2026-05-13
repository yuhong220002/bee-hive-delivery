# Server 代码规范

本文件是 `apps/server` 的常驻规则，任何涉及 server 端的改动都必须遵守。
全局规则见根目录 `AGENTS.md`，本文件仅补充 server 专属约束。

## 1. 技术栈

- Java 21 + Micronaut 4.10.x + Gradle
- ORM：Micronaut Data + Hibernate JPA
- 序列化：micronaut-serde-jackson
- 安全：micronaut-security-jwt
- 数据库：PostgreSQL（测试用 H2）
- Lombok（仅限 `@Getter @Setter @Slf4j @RequiredArgsConstructor` 等安全注解）

## 2. 包结构

按业务模块垂直切分，公共基础设施放 `common`：

```
com.xiaoyi.{module}/
  ├── controller/       # HTTP 入口
  ├── service/          # 业务逻辑
  ├── repository/       # 数据访问（Micronaut Data 接口）
  ├── entity/           # JPA 实体
  ├── dto/              # 请求/响应对象
  ├── enums/            # 枚举
  ├── exception/        # 模块级自定义异常
  ├── spi/              # 扩展点接口（按需）
  └── config/           # 模块配置类（按需）

com.xiaoyi.common/
  ├── model/            # BaseModel、ApiResponse 等基础类
  ├── filter/           # HTTP Filter
  ├── tenant/           # 多租户基础设施
  ├── repository/       # 公共 Repository 支持
  └── util/             # 工具类
```

## 3. 分层约定

| 层 | 注解 | DI 方式 | 备注 |
|---|---|---|---|
| Controller | `@Controller` + `@Secured` + `@ExecuteOn(TaskExecutors.BLOCKING)` | 构造器注入 | 所有阻塞 I/O Controller 必须标注 `@ExecuteOn(BLOCKING)` |
| Service | `@Singleton` | 构造器注入 | 业务逻辑唯一入口，禁止在 Controller 中写业务 |
| Repository | `@Repository` + `@TenantFiltering` | Micronaut Data 接口 | 查询必须带 tenantId 条件 |

- 构造器注入优先；可用 `@RequiredArgsConstructor` 简化，禁止字段注入 `@Inject`。

## 4. Entity 规范

- 继承 `BaseModel`（自动提供 ULID 主键、tenantId、createdTime、updatedTime）
- 表名前缀 `xy_`，如 `xy_scheduled_task_config`
- 字段用 `@Column(name = "snake_case")` 显式映射，标注 `nullable`、`length`
- 使用 `@Getter @Setter`，禁止 `@Data`（避免 equals/hashCode/toString 干扰 JPA）
- 唯一约束用 `@Table(uniqueConstraints = ...)` 声明

## 5. DTO 规范

- Response 类：Java `record` + `@Serdeable`
- Request 类：Java `record` + `@Serdeable`（新代码统一用 record）
- 命名：`{Action}{Domain}Request`（如 `TaskConfigCreateRequest`）、`{Domain}Response`（如 `TaskConfigResponse`）
- Entity → Response 的转换放在 Controller 的 private 方法中

## 6. 多租户（硬约束）

- 租户 ID 仅从 `X-Tenant-Id` Header 获取，`TenantHeaderFilter` 全局拦截
- Service 层通过 `TenantContextAccessor` 获取 tenantId
- Repository 接口标注 `@TenantFiltering`，查询方法必须包含 tenantId 参数
- 异步/响应式场景禁止依赖 ThreadLocal，必须用 `PropagatedContext` + `TenantContextElement`
- 示例：
  ```java
  var ctx = PropagatedContext.getOrEmpty()
      .plus(new TenantContextElement(tenantId));
  ctx.propagate(() -> service.handle(tenantId, request));
  ```

## 7. 异常处理

- 每个模块定义自己的异常类，放 `{module}/exception/` 下
- 命名：`{Domain}{Reason}Exception`（如 `UserTagNotFoundException`、`UserTagConflictException`）
- 继承 `RuntimeException`，只需提供 `(String message)` 构造器
- 全局错误处理依赖 `micronaut-problem-json`

## 8. 响应格式

- 统一包装：`ApiResponse<T>`（code=0 表示成功）
- Controller 返回 `HttpResponse<ApiResponse<T>>` 或 `HttpResponse<T>`（直接返回 DTO）
- 错误响应：`ApiResponse.error(code, message)`

## 9. 安全

- 默认启用 Micronaut Security（JWT）
- Controller 类级别标注 `@Secured(SecurityRule.IS_AUTHENTICATED)`
- 公开接口单独标注 `@Secured(SecurityRule.IS_ANONYMOUS)`
- 管理端点默认关闭，按需开启时配置 `sensitive: true`
- CORS 必须配置 `allowed-origins` 白名单，无跨域需求则关闭

## 10. 线程模型

- 阻塞 I/O Controller 必须 `@ExecuteOn(TaskExecutors.BLOCKING)`
- 禁止手动 `Executors` 与 `CompletableFuture.runAsync` 使用默认线程池
- 定时任务统一 `@Scheduled`

## 11. 配置

- 所有配置走 `application.yml`，敏感值用 `${ENV_VAR:default}` 占位
- 自定义配置用 `@ConfigurationProperties` 绑定
- Micronaut 插件与 platform 版本必须保持一致（当前 `micronautVersion` 在 `gradle.properties`）

## 12. 日志

- 使用 Lombok `@Slf4j`
- 结构化格式：`log.info("action key={} key={}", val, val)`
- 敏感字段（openid、remark、request body 等）必须脱敏或降级到 debug

## 13. 测试

- 框架：JUnit 5 + Mockito
- 测试数据库：H2（`testRuntimeOnly 'com.h2database:h2'`）
- 命名：单元测试 `{Class}Test`，集成测试 `{Class}IntegrationTest`
- 模式：`@BeforeEach` 初始化 mock，手动构造被测对象
- 验证命令：`cd apps/server && ./gradlew test`

## 14. 其他

- 编码 UTF-8，缩进 4 空格
- 多实例部署场景禁止仅使用进程内缓存/去重，必须使用 Redis 或数据库
- 优先使用 Java 21 特性（record、pattern matching、text block 等）

## 15. Micronaut + LangChain4j 集成基线（常驻）

- 依赖必须最小化按需引入：`micronaut-langchain4j-core` + `micronaut-langchain4j-processor` + 单一/少量 provider 模块，禁止一次性全量 provider 依赖。
- AI 能力默认使用 `ChatModel`/`AiService`，禁止新功能继续扩展 `LanguageModel` 旧接口。
- 密钥必须外部化注入（ENV/密钥管理），禁止硬编码与明文日志输出。
- 超时、重试、回退必须显式配置，禁止依赖 SDK 隐式默认值。
- 多租户路由必须绑定 `tenantId`，租户来源仅允许 `X-Tenant-Id` Header。
- 调用链必须支持主模型失败切换候选模型，且候选顺序可配置。
- `@Tool` 只允许暴露白名单能力；高风险写操作必须二次确认或走后端显式鉴权。
- 必须接入可观测性：至少记录请求/响应/错误、token 用量、延迟、回退次数。
- Chat memory 必须按会话隔离并可回收；同一 `memoryId` 禁止并发调用。
- 测试基线：路由命中、失败切换、密钥脱敏、跨租户隔离、至少一条集成调用路径必须覆盖。
