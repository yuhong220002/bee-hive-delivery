# youzan-live-debug

## 适用范围

- 本地 dev 环境下联调有赞开放平台接口
- 使用 `apps/server/.env` 与 dev 数据库中的 `xy_youzan_credential`
- 重点场景：订单、客户、标签、`yz_open_id` 批量详情查询

## 规则

- 只用于本地 dev 联调，不直接对线上环境做写操作。
- 凭证必须从 `apps/server/.env` + `xy_youzan_credential` 获取，不要手填密钥。
- 默认沿用 `apps/server/.env` 中已有的有赞地址与数据库配置。
- 所有输出默认脱敏；不要打印完整 `client_secret` 或 `access_token`。

## 本次新增接口

- 批量客户详情接口：`youzan.scrm.customer.list.yzopenid/1.0.0`
- 脚本入口：`.opencode/skills/youzan-live-debug/templates/probe-customer-list-yzopenid.sh`

## 已知行为（务必注意）

- 该接口在当前店铺大样本下已观察到“**批量返回不稳定**”现象：
  - 某次批量请求缺失的 `yz_open_id`，下一次重试时可能又会返回一部分；
  - 因此不要把单次返回结果当成最终完整结果。
- 当前项目已有线上实证：
  - 首次失败缺失 `49` 个 `yz_open_id`；
  - 对这 `49` 个做一次本地 skill 批量重试，可返回其中 `31` 个；
  - 再对剩余 `18` 个重试，又能返回其中 `15` 个。
- 使用建议：
  - 批量接口只作为主链路；
  - 缺失项必须做差集重试；
  - 最终仍缺失的 id 需要保留名单，不能默认当成“查无此人”。

## 使用方式

```bash
bash .opencode/skills/youzan-live-debug/templates/probe-customer-list-yzopenid.sh system '["yz_open_id_1","yz_open_id_2"]'
```

## 输出

- 请求参数回显
- HTTP JSON 响应
- 若成功，补充真实返回字段线索
