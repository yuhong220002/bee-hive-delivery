# juzi-live-debug

## 适用范围

- 本地 dev 环境下联调 Juzi 小组级接口。
- 使用 `apps/server/.env` 中的 `JUZI_API_URL`，结合运行日志中的 `token/chatId/contactId` 直连 Juzi 官方接口。
- 重点场景：消息回调未返回 `externalUserId`，需要通过 Juzi 查询接口补拿客户外部用户标识。

## 规则

- 本 skill 仅用于本地 dev 联调，不得默认对 prod 环境执行写操作。
- 默认优先使用日志里已有的 `token/chatId/contactId` 做只读查询，不依赖本地 server controller。
- 默认沿用 `apps/server/.env` 中已有的 `JUZI_API_URL`，不要手填其它环境地址。
- 所有输出默认脱敏；不要在结论中直接扩散完整 token。
- 查询优先级固定为：`/chat/get` -> `/contact/list?wxid=` -> `/chat/list`。
- `chatId` 只用于会话级补查，不得直接当作长期用户绑定主键。

## 本次新增接口

### `/message/sendByWecom`

- 场景：已知 `wecomUserId + externalUserId`，直接向该外部联系人发送测试文本。
- 请求方式：`POST`
- 关键参数：`token`、`wecomUserId`、`externalUserId`、`messageType`、`payload.text`
- 当前状态：仅在用户明确授权的真实联调中使用

### `/bot/list`

- 场景：获取当前小组下的托管账号列表与账号在线/AI 状态。
- 请求方式：`GET`
- 关键参数：`token`
- 当前状态：账号接入与状态联调主入口

### `/chat/get`

- 场景：已知 `chatId`，按单个会话补查 `externalUserId`。
- 请求方式：`GET`
- 关键参数：`token`、`chatId`
- 当前状态：推荐主路径

### `/contact/list`

- 场景：已知 `contactId(wxid)`，精确查询联系人资料并补查 `externalUserId`。
- 请求方式：`GET`
- 关键参数：`token`、`wxid`
- 当前状态：推荐二级兜底

### `/chat/list`

- 场景：已知 `chatId`，但单会话查询未返回有效 `externalUserId` 时，分页扫描会话列表补查。
- 请求方式：`GET`
- 关键参数：`token`、`pageSize`、`iterator`
- 当前状态：推荐末级兜底

## 已知行为（务必注意）

- `小组级接收消息回调` 文档明确说明：
  - 个人发消息时，`chatExternalUserId` 可能没有，`externalUserId` 是联系人的 id。
  - 企业成员场景下，`chatExternalUserId` 才可能是用户 id；如果没开通 `ExternalUserId`，该字段也可能为空。
- `获取指定会话` 文档说明：该接口就是给“收到事件后，按 `chatId` 补查会话信息”用的，因此非常适合作为回调补查主路径。
- `获取会话列表` 文档说明：列表数据可能有延迟，不适合作为首选精确查询。

## 模板脚本

- `templates/probe-juzi-bot-list.sh`
- `templates/probe-juzi-chat-get.sh`
- `templates/probe-juzi-contact-by-wxid.sh`
- `templates/probe-juzi-chat-list.sh`
- `templates/probe-juzi-send-by-wecom.sh`

## 使用方式

```bash
bash .opencode/skills/juzi-live-debug/templates/probe-juzi-bot-list.sh "$TOKEN"
bash .opencode/skills/juzi-live-debug/templates/probe-juzi-chat-get.sh "$TOKEN" "$CHAT_ID"
bash .opencode/skills/juzi-live-debug/templates/probe-juzi-contact-by-wxid.sh "$TOKEN" "$CONTACT_ID"
bash .opencode/skills/juzi-live-debug/templates/probe-juzi-chat-list.sh "$TOKEN" 200
bash .opencode/skills/juzi-live-debug/templates/probe-juzi-send-by-wecom.sh "$TOKEN" "$WECOM_USER_ID" "$EXTERNAL_USER_ID" "test from codex"
```

## 输出

- 统一先回显接口路径和关键请求参数（脱敏 token）。
- 成功时输出原始 JSON 响应。
- 结论必须指出是否拿到了 `externalUserId`，以及是通过哪条路径拿到的。
