# 获取AccessToken

## 基本信息
| 项目 | 内容 |
| --- | --- |
| 接口名称 | `getAccessToken` |
| 适用场景 | 获取企业微信 access token |
| 当前状态 | `已验证` |
| 接入方式 | Binarywang `WxCpService#getAccessToken()` |

## 对应实现
- 探测入口：`GET /api/v1/wework/probe/token`
- 当前项目实现：`apps/server/src/main/java/com/xiaoyi/wework/service/WeworkProbeService.java`
- 工厂：`apps/server/src/main/java/com/xiaoyi/wework/service/TenantAwareWxCpServiceFactory.java`
- 当前推荐本地联调脚本：`.opencode/skills/wework-live-debug/templates/get-wework-token.sh`

## 作用说明
这是所有企业微信能力的基础鉴权入口。当前仓库里的 Java 实现通过 Binarywang SDK 获取 access token；当前推荐的本地联调 skill 则直接调用 `${WEWORK_API_URL}/cgi-bin/gettoken`，并复用 dev 数据库里的 `xy_wework_config`。

## 当前联调结果
- 当前代理链路下成功获取到 access token
- 当前 probe 对 token 做了脱敏返回，只展示前后片段

## 验证边界
- 当前只验证了 `system` 租户配置
- 当前没有额外实现 Redis 级别 token 共享缓存，依赖 SDK 与当前进程内实例复用
