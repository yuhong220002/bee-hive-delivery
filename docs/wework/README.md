# 企业微信接口文档

## 接入方式
- SDK：`com.github.binarywang:weixin-java-cp:4.7.0`
- 当前项目实现目录：`apps/server/src/main/java/com/xiaoyi/wework/**/*`
- 多租户配置表：`xy_wework_config`
- 当前代理地址：`http://apiproxy.xiaoyifly.com/wecom-proxy`
- 当前推荐本地联调方式：`.opencode/skills/wework-live-debug/*` 直连 `apiproxy` 下的企微官方 API，不依赖本地 probe controller

## 多租户配置
- 租户来源：`X-Tenant-Id` Header
- 当前项目从 `xy_wework_config` 读取：`corp_id`、`agent_id`、`secret`、`enabled`
- 当前通过 `TenantAwareWxCpServiceFactory` 按 `tenantId` 构建并缓存 `WxCpService`

## 状态说明
- `已验证`：当前项目已通过代理真实打到企微接口并拿到成功返回
- `已验证（链路）`：当前项目已打通接口链路，但结果解释依赖样本数据

## 接口索引

### 鉴权接口
- [获取AccessToken](鉴权接口/获取AccessToken.md) - `已验证`

### 员工接口
- [获取部门成员列表](员工接口/获取部门成员列表.md) - `已验证（样本）`

### 标签接口
- [获取企业标签组列表](标签接口/获取企业标签组列表.md) - `已验证`

### 客户群接口
- [获取客户群列表](客户群接口/获取客户群列表.md) - `已验证`
- [获取客户群详情](客户群接口/获取客户群详情.md) - `已验证`

### 外部联系人接口
- [获取指定员工的外部联系人列表](外部联系人接口/获取指定员工的外部联系人列表.md) - `已验证`
- [获取外部联系人详情](外部联系人接口/获取外部联系人详情.md) - `已验证`
- [转换客户 external_userid](外部联系人接口/转换客户external_userid.md) - `已确认（需外部提供第三方/代开发 token）`
- [转换客户群成员 external_userid](外部联系人接口/转换客户群成员external_userid.md) - `已确认（需外部提供第三方/代开发 token）`
- [服务商 external_userid 转企业主体](外部联系人接口/服务商external_userid转企业主体.md) - `已打到官方接口，待真实样本复验`

## 当前验证边界
- 当前验证基于 `system` 租户从参考项目 dev 库迁入的企微配置
- 当前只验证了这批核心读取接口，不代表所有企微接口都已接通
- 当前没有接入会话存档 SDK、JS-SDK ticket、客户群发、欢迎语等更高阶能力
- 当前没有做 Redis 级别的 `WxCpService` 或 access token 跨实例缓存，只做了进程内工厂缓存
- `docs/wework/*` 中如果出现项目内 probe/SDK 入口，表示“仓库里的现有实现证据”；本地优先联调入口以 `.opencode/skills/wework-live-debug/*` 为准

## 参考来源
- 参考项目工厂：`/home/hyl/repository/xiaoyi/worktree/develop/apps/server/src/main/java/com/xiaoyifly/wework/service/TenantAwareWxCpServiceFactory.java`
- 参考项目配置模型：`/home/hyl/repository/xiaoyi/worktree/develop/apps/server/src/main/java/com/xiaoyifly/wework/model/WeworkConfig.java`
- 参考项目客户同步：`/home/hyl/repository/xiaoyi/worktree/develop/apps/server/src/main/java/com/xiaoyifly/wework/service/WeworkExternalUserSyncService.java`
- 参考项目标签同步：`/home/hyl/repository/xiaoyi/worktree/develop/apps/server/src/main/java/com/xiaoyifly/wework/service/WeworkTagSyncService.java`
- 参考项目群同步：`/home/hyl/repository/xiaoyi/worktree/develop/apps/server/src/main/java/com/xiaoyifly/wework/service/WeworkGroupSyncService.java`
