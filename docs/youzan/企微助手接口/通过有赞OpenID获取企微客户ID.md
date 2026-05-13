# 通过有赞OpenID获取企微客户ID

## 基本信息
| 项目 | 内容 |
| --- | --- |
| 接口名称 | `youzan.users.customer.get.externalUserId` |
| 版本 | `1.0.0` |
| 适用场景 | 已知 `yz_open_id`，查询企微侧 `external_user_id` |
| 当前状态 | `已验证（链路）` |
| 请求方式 | `POST` |
| 默认地址 | `https://open.youzanyun.com/api/youzan.users.customer.get.externalUserId/1.0.0?access_token=...` |

## 原文链接
- 官方文档入口（用户提供页面）: https://doc.youzanyun.com/v2/doc/cloud/token/CUvEwef7RiWJWyk3rkacSSo2n1p
- 官方文档首页: https://doc.youzanyun.com/

## 作用说明
这个接口用于把有赞侧的 `yz_open_id` 反查成企微客户 ID。它更适合做有赞用户与企微联系人之间的关联桥接。

## 核心参数
| 参数 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| `yz_open_id` | `String` | 是 | 有赞开放用户 ID |

## 请求示例
```json
{
  "yz_open_id": "2tkmWli51484329375938654208"
}
```

## 返回关注点
- `data`：企微客户 ID 字符串

## 当前项目证据
- 当前项目 probe：`apps/server/src/main/java/com/xiaoyi/youzan/service/YouzanProbeService.java`
- 当前项目 HTTP 入口：`apps/server/src/main/java/com/xiaoyi/youzan/controller/YouzanProbeController.java`
- 参考项目也已真实使用这条接口：`/home/hyl/repository/xiaoyi/worktree/develop/apps/server/src/main/java/com/xiaoyifly/youzan/sync/service/YouzanCustomerPhoneService.java`

## 当前联调结果
- 当前账号下接口可调，返回 `code=200`、`success=true`
- 这次测试所用 `yz_open_id` 返回的 `data` 为空字符串，说明当前样本没有映射到有效企微客户 ID

## 验证边界
- 当前只能确认“接口链路可用、请求参数正确、上游返回成功”。
- 当前不能确认“任意 `yz_open_id` 都能查到非空企微客户 ID”。是否返回有效映射，取决于该用户是否已在上游完成企微关联。

## 验证记录
| 日期 | 证据来源 | 结论 |
| --- | --- | --- |
| 2026-03-20 | 当前项目代理 live probe | 接口可调用，返回成功但样本结果为空 |
| 2026-03-20 | 参考项目代码 | 已用于真实业务链路 |
