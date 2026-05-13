# 获取AccessToken

## 基本信息
| 项目 | 内容 |
| --- | --- |
| 接口名称 | `POST /auth/token` |
| 适用场景 | 获取有赞开放平台 `access_token` |
| 当前状态 | `已验证` |
| 请求方式 | `POST` |
| 默认地址 | `https://open.youzanyun.com/auth/token` |

## 原文链接
- 官方文档入口（用户提供页面）: https://doc.youzanyun.com/v2/doc/cloud/token/Cu8Qw5GuViLHIpk1QMgc45w2nfb
- 官方文档首页: https://doc.youzanyun.com/

## 作用说明
这不是新的业务查询接口，而是有赞开放平台的 token 获取接口。当前项目已经通过 `YouzanAccessTokenService` 接入，并且后续所有业务 API 都依赖这条链路获取 `access_token`。

## 自用型应用常用参数
| 参数 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| `authorize_type` | `String` | 是 | 自用型应用固定传 `silent` |
| `client_id` | `String` | 是 | 应用 Client ID |
| `client_secret` | `String` | 是 | 应用 Client Secret |
| `grant_id` | `String` | 是 | 授权店铺 ID |

## 请求示例
```json
{
  "client_id": "your-client-id",
  "client_secret": "your-client-secret",
  "authorize_type": "silent",
  "grant_id": "115887530"
}
```

## 返回关注点
- `data.access_token`
- `data.refresh_token`
- `data.expires`
- `data.authority_id`

## 当前项目证据
- 接入文件：`apps/server/src/main/java/com/xiaoyi/youzan/service/YouzanAccessTokenService.java`
- 当前项目已经用这条链路真实打通了订单列表、客户列表、客户详情等接口。

## 验证记录
| 日期 | 证据来源 | 结论 |
| --- | --- | --- |
| 2026-03-20 | 当前项目 direct call + proxy call | token 获取成功并驱动后续 API 调用 |
