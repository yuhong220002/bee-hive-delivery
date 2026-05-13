# feishu-doc

## 适用范围

- 通过飞书开放平台 API 创建飞书在线文档并写入内容
- 使用本 skill 目录下 `.env` 文件存储的飞书应用凭证
- 重点场景：创建文档、写入 Block 内容、查询文档信息

## 规则

- 凭证必须从本 skill 目录的 `.env` 文件获取，不要手填密钥。
- 所有输出默认脱敏；`app_secret` 和 `access_token` 只允许在脚本变量中短暂使用，不要直接打印完整值。
- Python helper 脚本保持 `stdlib-only`，默认只依赖系统 `python3`，不要求 virtualenv。
- 文档 API 频率限制 3 次/秒（创建/写入），遇到 99991400 错误码指数退避。
- 大文档分批写入，每批不超过 50 个 block，批次间 sleep 350ms。
- 创建文档只能创建空文档（指定标题），内容需单独通过创建 Block 写入。

## 凭证配置

首次使用前需填写 `.skills/feishu-doc/.env`：

```
FEISHU_APP_ID=cli_xxxxxx
FEISHU_APP_SECRET=xxxxxxxxxx
FEISHU_FOLDER_TOKEN=          # 可选，空=根目录
FEISHU_AUTH_TYPE=user         # tenant（应用身份）或 user（个人账号）
```

获取方式：https://open.feishu.cn → 创建企业自建应用 → 凭证与基础信息

应用权限要求：`docx:document`、`docx:document.block:convert`、`drive:drive`

安全设置重定向 URL：`http://localhost:9292/callback`（OAuth 登录用）

## 认证方式

### tenant 模式（默认）

- 用 `FEISHU_APP_ID` + `FEISHU_APP_SECRET` 换取 `tenant_access_token`
- 文档以应用身份创建，仅能写入应用自建目录
- 无需额外操作

### user 模式（推荐）

- 文档以你的个人账号身份创建，可写入个人文件夹
- 首次使用需跑 `login-feishu.sh` 完成 OAuth 授权
- token 缓存在 `.user_token_cache`，过期后需重新登录

## 凭证与调用链路

1. `.skills/feishu-doc/.env` 提供 `FEISHU_APP_ID`、`FEISHU_APP_SECRET`、`FEISHU_FOLDER_TOKEN`、`FEISHU_AUTH_TYPE`。
2. `FEISHU_AUTH_TYPE=user` 时，`templates/login-feishu.sh` 通过 OAuth 获取 `user_access_token` 并缓存。
3. `templates/get-feishu-token.sh` 根据 `FEISHU_AUTH_TYPE` 返回对应 token（脱敏）。
4. `templates/create-doc.sh` 创建空文档，返回 `document_id`。
5. `templates/write-blocks.sh` 向文档写入 Block 内容。
6. `templates/get-doc-info.sh` 查询文档元信息。

## 目标接口

### `POST /auth/v3/tenant_access_token/internal`

- 场景：获取 tenant_access_token（应用身份）
- 当前状态：已验证

### `POST /auth/v3/app_access_token/internal`

- 场景：获取 app_access_token（OAuth 换 user token 的中间步骤）
- 当前状态：已验证

### `POST /authen/v1/oidc/access_token`

- 场景：用 OAuth code 换取 user_access_token
- 当前状态：待验证（需先配好重定向 URL）

### `POST /docx/v1/documents`

- 场景：创建新版空文档
- 关键参数：`title`、`folder_token`（可选）
- 注意：tenant_access_token 仅能写入应用自建目录
- 当前状态：已验证

### `POST /docx/v1/documents/:document_id/blocks/:document_id/children`

- 场景：向文档追加 Block 内容
- 关键参数：`children`（Block 数组）、`index`（-1 为末尾）
- 当前状态：已验证

### `GET /docx/v1/documents/:document_id`

- 场景：获取文档标题和版本号
- 当前状态：已验证

## Block 类型速查

| block_type | 类型 | 说明 |
|---|---|---|
| 2 | text | 正文段落 |
| 3 | heading1 | 一级标题 |
| 4 | heading2 | 二级标题 |
| 5 | heading3 | 三级标题 |
| 12 | bullet | 无序列表 |
| 13 | ordered | 有序列表 |
| 14 | code | 代码块 |
| 15 | quote | 引用 |
| 17 | todo | 待办 |
| 22 | divider | 分割线 |
| 31 | table | 表格（含 table_cell = 32） |

## 模板脚本

- `templates/_feishu_common.sh` — 共享函数（加载凭证、获取 token、脱敏）
- `templates/login-feishu.sh` — OAuth 登录，获取 user_access_token
- `templates/get-feishu-token.sh` — 获取 token（根据 AUTH_TYPE 自动切换）
- `templates/md-to-feishu.py` — **Markdown → 飞书文档一键转换（推荐）**
- `templates/create-doc.sh` — 创建空文档
- `templates/write-blocks.sh` — 写入 Block 内容（手工 JSON）
- `templates/get-doc-info.sh` — 查询文档信息

## 使用方式

```bash
# 首次使用（user 模式）：OAuth 登录
bash .skills/feishu-doc/templates/login-feishu.sh

# ── Markdown 一键转飞书文档 ──
# 新建文档：
python3 .skills/feishu-doc/templates/md-to-feishu.py docs/xxx.md
# 新建文档 + 自定义标题：
python3 .skills/feishu-doc/templates/md-to-feishu.py --title "我的文档" docs/xxx.md
# 覆盖已有文档：
python3 .skills/feishu-doc/templates/md-to-feishu.py --doc-id FGJxxxxxx docs/xxx.md

# ── 底层脚本（需要手动拼 JSON 时使用）──
# 创建文档（以个人账号身份）
bash .skills/feishu-doc/templates/create-doc.sh "文档标题"

# 写入 Block 内容（需先准备 JSON 文件）
bash .skills/feishu-doc/templates/write-blocks.sh doxcnXXXXXX /tmp/blocks.json

# 查询文档信息
bash .skills/feishu-doc/templates/get-doc-info.sh doxcnXXXXXX
```

## 输出要求

- 统一先回显请求参数
- 成功时输出结构化 JSON 响应
- `get-feishu-token.sh` 默认脱敏输出；`--token-only` 时只输出明文 token 供脚本复用
- `md-to-feishu.py` 成功后输出 `✅ https://feishu.cn/docx/{doc_id}`
