# wework-api-doc-search

## 必读

- `docs/wework/README.md`
- `docs/wework/**/*`
- `/home/hyl/repository/xiaoyi/worktree/develop/apps/server/src/main/java/com/xiaoyifly/wework/**/*`

## 规则

- 证据优先级固定为：企业微信官方开发文档 > Binarywang SDK 官方类/方法 > 参考仓库代码 > 官方社区/论坛线索。
- 只有拿到企业微信官方详情页或官方接口文档时，才能把接口写成“已确认”。
- 只有拿到 Binarywang SDK 官方方法与官方文档可交叉印证时，才可以标注为 `较高置信`。
- 只有参考仓库代码、社区帖子、论坛讨论或公开样例时，一律标注为 `未验证`。
- 未拿到足够官方证据时，禁止把候选接口写成已确认结论。
- 官方文档入口优先使用：
  - `https://developer.work.weixin.qq.com/`
  - `https://developer.work.weixin.qq.com/document/`
- 当前项目默认企微代理地址是 `http://apiproxy.xiaoyifly.com/wecom-proxy`，真实联调时应优先复用它。
- 如果参考仓库路径不存在或不可访问，必须在输出中明确记录“参考仓库证据缺失”，不得默认跳过该证据层。

## 步骤

1. 先确认目标场景，是 access token、外部联系人、客户群、企业标签、JS-SDK、会话存档，还是别的企微能力域。
2. 先读 `docs/wework/README.md` 与现有 `docs/wework/*`，避免重复查已经收敛过的接口。
3. 去企业微信官方文档首页和接口文档目录检索中文接口名、英文路径、请求参数和返回结构。
4. 同时检查 Binarywang SDK 是否已有现成方法，优先确认：
   - `WxCpService`
   - `ExternalContactService`
   - `GroupChat` / `CorpTag` / `Jsapi` 等相关能力入口
5. 再回到参考仓库 `/home/hyl/repository/xiaoyi/worktree/develop/` 检索 `WxCpService`、`externalcontact`、`groupchat`、`corpTag`、`jsapi` 等调用模式，重点看 `apps/server/src/main/java/com/xiaoyifly/wework/**/*`。
6. 若官方文档仍不完整，再用企业微信官方社区/论坛与公开代码样例补充参数线索，但必须明确标记为辅助证据。
7. 输出时按场景归纳：接口中文名、官方路径/SDK 方法、适用场景、核心参数、原文链接、证据等级、是否已在当前项目或参考项目中使用。
8. 若最终仍无法确认，明确写出“未验证”与下一步建议，不得伪造确定性。

## 执行流程

当用户不是只问“文档在哪里”，而是要求把新企微接口真正接进项目时，固定按下面顺序执行：

1. 拉取文档
   - 优先拉企业微信官方文档页。
   - 同时对照 Binarywang SDK 的官方方法或类名，确认是否已有封装。
   - 若官方页不直观或版本口径混乱，再用参考项目代码校对请求链路。
2. 确认契约
   - 输出最小可编码信息：`接口中文名`、`官方路径/SDK 方法`、`请求参数`、`返回关键字段`、`权限前提`。
   - 如果契约不完整，必须明确哪些参数是“已确认”，哪些只是“高概率推断”。
3. 实现代码
   - 优先复用当前项目的 `TenantAwareWxCpServiceFactory`、`WeworkProbeService`、`WeworkProbeController`。
   - 默认先加最小只读 probe，不要一开始就做正式业务编排。
   - 若接口属于已有 probe 的参数扩展，优先扩展现有入口，而不是新建重复 controller。
4. 真实调通
   - 默认走当前企微代理链路：`http://apiproxy.xiaoyifly.com/wecom-proxy`。
   - 必须记录真实返回：成功字段、错误码、权限限制、样本 ID。
   - 如果接口失败，先判断是参数错误、配置问题、代理问题还是接口权限问题。
5. 回填文档
   - 在 `docs/wework` 下按“每个接口一个文档”记录：官方文档链接、SDK 方法、当前项目验证结果、验证边界。
   - 同步更新 `docs/wework/README.md` 中的状态与结论。

## 实现约束

- 默认先做 `probe`，后做正式 `service`。
- 新接口没有真实调通前，不要在文档里写成“已验证”。
- 如果接口只是用于探路且最终没有成为正式方案，完成结论后应删除对应 probe 和文档，避免误导后续使用。
- 若已经找到更直接、已验证的正式链路，应删除中间探路接口，不保留无用代码。

## 常用检索词

- 中文接口名，例如：`获取客户群列表`、`获取外部联系人详情`
- 官方英文路径，例如：`externalcontact/list`, `externalcontact/get`, `externalcontact/groupchat/list`
- Binarywang 类/方法名，例如：`WxCpService`, `getCorpTagList`, `getGroupChat`, `listExternalContacts`
- 场景词，例如：`企微 标签组`, `企微 客户群`, `企微 外部联系人`

## 官方入口

- 企业微信开发者中心：`https://developer.work.weixin.qq.com/`
- 企业微信文档中心：`https://developer.work.weixin.qq.com/document/`
- Binarywang 文档与仓库（辅助）：`https://github.com/binarywang/WxJava`

## 证据等级判定

- `已确认`：已有企业微信官方接口文档页，且当前问题能直接映射到该接口。
- `较高置信`：没有拿到最直观的官方详情页，但已拿到 Binarywang 官方方法 + 官方文档入口交叉印证。
- `未验证`：只有参考仓库代码、论坛问答、社区线索或公开样例。

## 输出

- 检索结论清单（接口中文名、官方路径/SDK 方法、适用场景、证据等级）
- 原文链接与参考代码路径
- 已确认项、较高置信项、未验证项的边界说明
- 若需继续验证，给出下一步联调建议
