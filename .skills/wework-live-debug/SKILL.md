# wework-live-debug

## 必读

- `apps/server/.env`
- `apps/server/.env.example`
- `docs/wework/README.md`
- `docs/wework/鉴权接口/获取AccessToken.md`
- `docs/wework/员工接口/获取部门成员列表.md`
- `docs/wework/标签接口/获取企业标签组列表.md`
- `docs/wework/客户群接口/获取客户群列表.md`
- `docs/wework/客户群接口/获取客户群详情.md`
- `docs/wework/外部联系人接口/获取指定员工的外部联系人列表.md`
- `docs/wework/外部联系人接口/获取外部联系人详情.md`
- `docs/wework/外部联系人接口/转换客户external_userid.md`
- `docs/wework/外部联系人接口/转换客户群成员external_userid.md`
- `docs/wework/外部联系人接口/服务商external_userid转企业主体.md`
- `apps/server/src/main/java/com/xiaoyi/wework/entity/WeworkConfig.java`

## 规则

- 本 skill 仅用于本地 dev 联调，不得默认对 prod 环境执行写操作。
- dev 环境配置优先读取 `apps/server/.env`，不要手填数据库账号、企微代理地址或 corp secret。
- 企微凭证必须来自 `xy_wework_config`，按 `tenant_id` 读取 `corp_id`、`agent_id`、`secret`。
- 所有直连企微脚本默认通过 `WEWORK_API_URL=http://apiproxy.xiaoyifly.com/wecom-proxy` 发起请求，不依赖当前项目的 controller、JWT 或 SDK probe。
- 如果 `apps/server/.env` 中 `WEWORK_API_URL` 不是 `http://apiproxy.xiaoyifly.com/wecom-proxy`，脚本必须直接失败并提示当前联调可能触发企微白名单或网络差异问题。
- 默认只输出脱敏结果；`corp_secret` 和 `access_token` 只允许在脚本变量中短暂使用，不要直接打印完整值。
- 直连脚本只依赖 `.env`、dev 数据库和 `apiproxy`，不依赖本地 server 是否已启动。
- Python helper 脚本必须保持 `stdlib-only`，默认只依赖系统 `python3`，不要求激活 virtualenv。
- 如果未来确实需要第三方 Python 包，必须把依赖收敛到 skill 自己的 `.venv`，并在 skill 中显式写出初始化命令；当前版本禁止隐式依赖任意全局包。
- `get_new_external_userid` 与 `groupchat/get_new_external_userid` 需要外部提供的第三方/代开发应用 token，禁止默认回退到企业自建应用 token。
- `from_service_external_userid` 使用企业自建应用 token；当前 skill 可以直接复用 `get-wework-token.sh`。

## 目标接口

### `cgi-bin/gettoken`

- 场景：获取当前租户的企微 access token。
- 请求方式：`GET`
- 关键参数：`corpid`、`corpsecret`
- 当前状态：`已验证`

### `cgi-bin/user/list`

- 场景：获取指定部门成员列表，或通过根部门递归获取全企业成员 `userid` 清单。
- 请求方式：`GET`
- 当前样本：`department_id=1`、`fetch_child=1`、`status=0`
- 当前状态：`已验证（样本）`

### `cgi-bin/externalcontact/get_corp_tag_list`

- 场景：获取企业标签组和标签列表。
- 请求方式：`POST`
- 当前状态：`已验证`
- 当前样本：成功返回 `24` 个标签组

### `cgi-bin/externalcontact/groupchat/list`

- 场景：分页获取客户群列表。
- 请求方式：`POST`
- 当前样本：`limit=20`、`offset=0`
- 当前状态：`已验证`

### `cgi-bin/externalcontact/groupchat/get`

- 场景：获取指定客户群详情。
- 请求方式：`POST`
- 当前样本：`chat_id=wrleXrDwAATMO4tZz-XwkyTISb9TpqRQ`、`need_name=1`
- 当前状态：`已验证`

### `cgi-bin/externalcontact/list`

- 场景：获取指定员工负责的外部联系人列表。
- 请求方式：`GET`
- 当前样本：`userid=19905818276`
- 当前状态：`已验证`

### `cgi-bin/externalcontact/get`

- 场景：获取指定外部联系人详情。
- 请求方式：`GET`
- 当前样本：`external_userid=wmleXrDwAA4KfUGaAAa6ExTeWVhkgzyg`
- 当前状态：`已验证`

### `wework.externalcontact.chain`

- 场景：验证“群列表 -> 群详情 -> 群主 -> 外部联系人列表 -> 联系人详情”整条直连链路。
- 当前状态：`已验证（链路）`

### `cgi-bin/externalcontact/get_new_external_userid`

- 场景：将企业主体下的 `external_userid` 转换为服务商主体下的 `external_userid`。
- 请求方式：`POST`
- 关键参数：`external_userid_list`
- 调用 token：外部提供的第三方/代开发应用 token
- 当前状态：`已确认（需外部提供第三方/代开发 token）`

### `cgi-bin/externalcontact/groupchat/get_new_external_userid`

- 场景：将客户群成员在企业主体下的 `external_userid` 转换为服务商主体下的 `external_userid`。
- 请求方式：`POST`
- 关键参数：`chat_id`、`external_userid_list`
- 调用 token：外部提供的第三方/代开发应用 token
- 当前状态：`已确认（需外部提供第三方/代开发 token）`

### `cgi-bin/externalcontact/from_service_external_userid`

- 场景：将服务商主体下的 `external_userid` 转回企业主体下的 `external_userid`。
- 请求方式：`POST`
- 关键参数：`external_userid`、`source_agentid`
- 调用 token：企业自建应用 token
- 当前状态：`已打到官方接口，待真实样本复验`

## 凭证与调用链路

1. `apps/server/.env` 提供 `JDBC_URL`、`DB_USERNAME`、`DB_PASSWORD`、`WEWORK_API_URL`。
2. `xy_wework_config` 按 `tenant_id` 保存 `corp_id`、`agent_id`、`secret`、`enabled`。
3. `templates/get-wework-token.sh` 从数据库读取租户企微配置后，直接调用 `${WEWORK_API_URL}/cgi-bin/gettoken`。
4. 其他模板脚本统一复用 `get-wework-token.sh` 或共享 helper 获取 token 后，再直调对应企微官方路径。

## 模板脚本

- `templates/get-wework-token.sh`
- `templates/probe-wework-employee-list.sh`
- `templates/probe-wework-tag-groups.sh`
- `templates/probe-wework-group-list.sh`
- `templates/probe-wework-group-detail.sh`
- `templates/probe-wework-external-contacts.sh`
- `templates/probe-wework-external-contact-detail.sh`
- `templates/probe-wework-get-new-external-userid.sh`
- `templates/probe-wework-groupchat-get-new-external-userid.sh`
- `templates/probe-wework-from-service-external-userid.sh`

## 使用方式

```bash
bash .opencode/skills/wework-live-debug/templates/get-wework-token.sh system
bash .opencode/skills/wework-live-debug/templates/get-wework-token.sh --token-only system

bash .opencode/skills/wework-live-debug/templates/probe-wework-employee-list.sh system 1 1 0
bash .opencode/skills/wework-live-debug/templates/probe-wework-tag-groups.sh system
bash .opencode/skills/wework-live-debug/templates/probe-wework-group-list.sh system 20 0
bash .opencode/skills/wework-live-debug/templates/probe-wework-group-detail.sh system wrleXrDwAATMO4tZz-XwkyTISb9TpqRQ 1
bash .opencode/skills/wework-live-debug/templates/probe-wework-external-contacts.sh system 19905818276 1000
bash .opencode/skills/wework-live-debug/templates/probe-wework-external-contact-detail.sh system wmleXrDwAA4KfUGaAAa6ExTeWVhkgzyg

bash .opencode/skills/wework-live-debug/templates/probe-wework-get-new-external-userid.sh \"$WEWORK_ACCESS_TOKEN\" '[\"woleXrDwAA...\"]'
bash .opencode/skills/wework-live-debug/templates/probe-wework-groupchat-get-new-external-userid.sh \"$WEWORK_ACCESS_TOKEN\" wrleXrDwAATMO4tZz-XwkyTISb9TpqRQ '[\"woleXrDwAA...\"]'
bash .opencode/skills/wework-live-debug/templates/probe-wework-from-service-external-userid.sh system wmleXrDwAA4KfUGaAAa6ExTeWVhkgzyg 100001
```

## 输出要求

- 统一先回显 `tenant_id`、接口路径和关键请求参数。
- 成功时输出原始 JSON 响应。
- `get-wework-token.sh` 默认只输出脱敏 token；显式传 `--token-only` 时才只输出明文 token，供其他脚本内部复用。
- 对需要外部 token 的脚本，只允许读取显式传入的 token 参数，不自行回退企业自建应用凭证。
