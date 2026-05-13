# 有赞接口文档

## 文档入口
- 官方文档首页: https://doc.youzanyun.com/
- 官方 API 列表入口: https://doc.youzanyun.com/list/API/

## 状态说明
- `已验证`: 当前项目或参考项目已有代码使用，且当前项目已通过代理真实打到有赞网关或业务接口。
- `较高置信`: 已检索到官方文档或官方更新记录，且和参考项目/现有实现基本一致，但当前项目未单独做该接口 live 验证。
- `未验证`: 目前只有官方入口或外部线索，没有拿到足够强的官方场景文档闭环，不应直接作为确定方案。

## 订单接口
- [查询单笔订单详情](交易接口/查询单笔订单详情.md) - `youzan.trade.get/4.0.0` - `较高置信`
- [查询订单列表（时间范围/增量）](交易接口/查询订单列表（时间范围或增量）.md) - `youzan.trades.sold.get/4.0.4` - `已验证`

## 鉴权接口
- [获取AccessToken](鉴权接口/获取AccessToken.md) - `POST /auth/token` - `已验证`

## 客户接口
- [查询客户列表](客户接口/查询客户列表.md) - `youzan.scrm.customer.list/1.0.0` - `已验证`
- [按手机号查询客户列表](客户接口/按手机号查询客户列表.md) - `youzan.scrm.customer.list.phone/1.0.0` - `已验证`
- [根据yz_open_id批量查询客户信息](客户接口/根据yz_open_id批量查询客户信息.md) - `youzan.scrm.customer.list.yzopenid/1.0.0` - `已验证`
- [查询客户详情](客户接口/查询客户详情.md) - `youzan.scrm.customer.detail.get/1.0.1` - `已验证`
- [搜索客户列表（候选）](客户接口/搜索客户列表（候选）.md) - `youzan.scrm.customer.search/3.1.0` - `未验证`

## 标签接口
- [查询客户标签关系](标签接口/查询客户标签关系.md) - `youzan.scrm.tagrelation.query/1.0.0` - `未验证（当前 live 返回 invalid params）`
- [查询标签组列表](标签接口/查询标签组列表.md) - `youzan.scrm.tag.category.list/1.0.1` - `已验证（权限受限）`
- [查询标签组详情](标签接口/查询标签组详情.md) - `youzan.scrm.tag.category.get/1.0.0` - `已验证`

## 企微助手接口
- [通过有赞OpenID获取企微客户ID](企微助手接口/通过有赞OpenID获取企微客户ID.md) - `youzan.users.customer.get.externalUserId/1.0.0` - `已验证`

## 当前判断
- 单笔订单详情优先使用 `youzan.trade.get`。
- 时间范围订单、增量订单优先使用 `youzan.trades.sold.get`，增量场景优先传 `start_update` / `end_update`。
- token 获取走 `POST /auth/token`，当前项目已由 `YouzanAccessTokenService` 接入并真实可用。
- 如果你要分页获取客户列表，当前已验证可用的接口是 `youzan.scrm.customer.list`。
- `youzan.scrm.customer.list` 的 9 参数契约已在本地文档和调试工具中对齐；但除 `page_no`、`page_size`、`tag_ids` 外，其余新增筛选参数当前仍未在本仓库单独做 live 复验。
- 如果你手里有手机号，当前最稳的客户精确查询入口是 `youzan.scrm.customer.list.phone`。
- 如果你手里有一批 `yz_open_id`，优先使用 `youzan.scrm.customer.list.yzopenid/1.0.0` 做批量详情查询；当前仓库已完成本地 live 验证。
- “指定用户详情”当前已验证可用的是 `youzan.scrm.customer.detail.get/1.0.1`，并且可直接返回 `tags` 列表。
- 如果你手里有 `yz_open_id` 并且只是想查用户已有标签，当前仓库已经沉淀了 `youzan.scrm.tagrelation.query/1.0.0` 的脚本入口，但这次 live 仍返回 `141500101 invalid params`，暂时不能当成已验证链路。
- `youzan.users.customer.get.externalUserId` 当前只验证到“接口可调用且成功返回”，不代表任意 `yz_open_id` 都一定能映射出非空企微客户 ID。
- `youzan.scrm.customer.detail.get` 当前只验证了 `1.0.1 + account_type=2 + account_id=手机号` 这一路径可用，不要外推到其他版本或其他账户类型。
- `youzan.scrm.tag.category.list` 当前已确认接口存在且请求参数正确，但在当前店铺/权限下返回 `4204 没有操作权限`，所以只能确认“接口与契约存在”，不能确认“当前账号可取到标签组列表”。
- `youzan.scrm.tag.category.get` 当前已真实打通，可通过 `tag_category_id` 获取单个标签组详情和组内标签列表；已实测 `RFM-累计消费金额 -> tag_category_id=386311 -> tag_id=10485079 -> customer.list(tag_ids)` 这条链路可拿到客户列表。
- “增量用户”是否支持按更新时间窗口拉取，目前仍未确认；`youzan.scrm.customer.search` 先保留为候选接口，不建议在未继续验证前直接定案。
