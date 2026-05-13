# 根据 yz_open_id 批量查询客户信息

## 基本信息
| 项目 | 内容 |
| --- | --- |
| 接口名称 | `youzan.scrm.customer.list.yzopenid` |
| 版本 | `1.0.0` |
| 适用场景 | 根据一批 `yz_open_id` 批量查询客户详情信息 |
| 当前状态 | `已验证` |
| 请求方式 | `POST` |
| 默认地址 | `https://open.youzanyun.com/api/youzan.scrm.customer.list.yzopenid/1.0.0?access_token=...` |

## 原文链接
- 官方更新公告：`https://doc.youzanyun.com/resource/notice-update/27201/45048/61410`
- 官方 API 列表入口：`https://doc.youzanyun.com/list/API/`
- 官方文档首页：`https://doc.youzanyun.com/`

## 作用说明
这个接口用于根据一批 `yz_open_id` 批量获取客户信息，适合作为“客户列表发现 -> 批量详情补齐”的中间桥梁。相比逐个调用 `youzan.scrm.customer.detail.get`，它更适合在 scheduler chunk 中按 50 个 `yz_open_id` 一批做详情回填。

## 核心参数
| 参数 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| `yz_open_ids` | `Set<String>` | 是 | 有赞用户 ID 集合，一次最多支持 `50` 个 |
| `is_do_ext_point` | `Boolean` | 否 | 是否触发扩展点逻辑，默认建议传 `false` |

## 请求示例
```json
{
  "yz_open_ids": [
    "hijaMaXo655846060803006464",
    "sCYqK5Dm927263245973196800"
  ],
  "is_do_ext_point": false
}
```

## 返回关注点
- `data[]`
- `data[].yz_open_id`
- `data[].mobile`
- `data[].show_name`
- `data[].tags`
- `data[].tag_ids`
- `data[].cards`
- `data[].rights`

## 当前项目证据
- 官方更新公告明确列出该接口：`youzan.scrm.customer.list.yzopenid.1.0.0`
- 当前仓库本地 skill 已补充脚本：`.opencode/skills/youzan-live-debug/templates/probe-customer-list-yzopenid.sh`
- 当前仓库 Java probe 已补充 `YouzanProbeService.probeCustomerListByYzOpenIds(...)` 与 `YouzanProbeController /customer-list-yzopenid` 入口。
- 当前项目本地 live 返回 `code=200`、`success=true`，并返回 `data[]` 数组结构，字段已确认包含：
  - `yz_open_id`
  - `created_time`
  - `updated_time`
  - `latest_avatar`
  - `latest_nickname`
  - `social_info.mobile`
  - `social_info.wx_nickname`
  - `label_info.is_member`
  - `label_info.customer_node_kdt_id`
  - `label_info.member_created_time`

## 接入建议
- 在批量客户同步场景中，优先用 `customer.list` 获取 `yz_open_id`，再以最多 `50` 个 `yz_open_id` 为一组调用这条接口。
- scheduler 逻辑 chunk 若按 `100` 客户一组，则底层建议拆成 `2` 次本接口调用。
- 若返回结构稳定且覆盖详情字段，可优先使用本接口替代逐个 `customer.detail.get`。

## 验证边界
- 当前已完成本地 skill live 调用，接口存在性、批量请求体和主要返回字段已在本仓库内闭环验证。
- 仍需在更大样本下观察是否会出现部分 `yz_open_id` 缺失返回的问题。

## 验证记录
| 日期 | 证据来源 | 结论 |
| --- | --- | --- |
| 2026-03-26 | 官方更新公告 | 确认接口存在，名称与版本成立 |
| 2026-03-26 | 本地调研与代码方案 | 确认适合作为用户 RAW 同步的批量详情接口候选 |
| 2026-03-26 | 本地 skill live 调用 | 已成功返回 `data[]` 客户详情数组，可作为批量详情主链路 |
