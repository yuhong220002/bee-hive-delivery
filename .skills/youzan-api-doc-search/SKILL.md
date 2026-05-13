---
name: youzan-api-doc-search
description: 当任务涉及查找新的有赞 API、定位官方文档入口或判断某个接口是否属于开放平台能力时使用。该 skill 固化有赞 API 文档检索顺序、证据分级规则与落地执行顺序。
---

## 必读

- `docs/youzan/README.md`
- `docs/youzan/**/*`
- `/home/hyl/repository/xiaoyi/worktree/develop/apps/server/src/main/java/com/xiaoyifly/youzan/**/*`

## 规则

- 证据优先级固定为：官方详情页 > 官方 API 列表页 > 官方更新公告/官方消息列表 > 参考仓库代码 > 官方社区/论坛线索。
- 只有拿到官方详情页时，才能把接口写成“已确认”。
- 只有拿到官方 API 列表页或官方更新公告/官方消息列表时，才可以标注为 `较高置信`。
- 只有参考仓库代码、社区帖子、论坛讨论或公开样例时，一律标注为 `未验证`。
- 未拿到足够官方证据时，禁止把候选接口写成已确认结论。
- 官方文档入口优先使用 `https://doc.youzanyun.com/` 与 `https://doc.youzanyun.com/list/API/`。
- 如果已知接口名但搜不到详情页，先查官方 API 列表页和官方更新公告，再回到参考仓库按接口名检索。
- 社区、论坛、GitHub 示例只能用于补充参数线索或版本线索，不能单独作为最终定案依据。
- 遇到 `youzan.scrm.*`、`youzan.crm.*`、`youzan.retail.*`、`youzan.mei.*` 等命名空间时，必须提示可能存在业务线、套餐或行业包限制。
- 如果参考仓库路径不存在或不可访问，必须在输出中明确记录“参考仓库证据缺失”，不得默认跳过该证据层。

## 步骤

1. 先确认目标场景，是单笔查询、范围查询、增量同步、详情回查，还是标签、会员、订单等业务域。
2. 先读 `docs/youzan/README.md` 与现有 `docs/youzan/*`，避免重复查已经收敛过的接口。
3. 去官方首页 `https://doc.youzanyun.com/` 和 API 列表页 `https://doc.youzanyun.com/list/API/` 检索接口名、业务域关键词和中文场景词。
4. 固定检查官方消息列表 `https://doc.youzanyun.com/list/MSG/` 与官方更新公告 `https://doc.youzanyun.com/resource/notice-update/`，确认是否存在对应接口、消息名、版本变更或命名空间线索。
5. 若详情页难以直接搜到，再回到官方 API 列表页、官方更新公告与官方消息列表交叉确认接口名、版本号和命名空间是否存在。
6. 同时在参考仓库 `/home/hyl/repository/xiaoyi/worktree/develop/` 检索 `youzan.` 接口名，重点看 `apps/server/src/main/java/com/xiaoyifly/youzan/**/*`、`apps/server/src/main/java/com/xiaoyifly/tag/**/*`、`apps/server/src/main/java/com/xiaoyifly/wework/**/*` 中的真实调用；若路径不存在，必须明确记录该证据层缺失。
7. 若官方文档仍不完整，再用官方社区、论坛与公开代码样例补充参数线索，但必须明确标记为辅助证据。
8. 输出时按场景归纳：接口名称、版本、适用场景、核心参数、原文链接、证据等级、是否已在当前项目或参考项目中使用。
9. 若最终仍无法确认，明确写出“未验证”与下一步建议，不得伪造确定性。

## 执行流程

当用户不是只问“文档在哪里”，而是要求把新接口真正接进项目时，固定按下面顺序执行：

1. 拉取文档
   - 优先拉官方详情页或 token 页。
   - 若页面是前端渲染，先保存 HTML，再提取标题、接口名、版本、参数、返回结构。
   - 若仍拿不到完整正文，再用官方 API 列表、更新公告、论坛答复补全契约。
2. 确认契约
   - 输出最小可编码信息：`API 名称`、`版本`、`请求方式`、`核心参数`、`返回关键字段`、`是否收费/权限受限`。
   - 如果契约不完整，必须明确哪些参数是“已确认”，哪些只是“高概率推断”。
3. 实现代码
   - 优先复用当前项目的 `YouzanApiClient`、`YouzanProbeService`、`YouzanProbeController`。
   - 默认先加最小只读 probe，不要一开始就做正式业务编排。
   - 若接口属于已有能力的参数扩展，优先扩展现有 probe，而不是新建重复入口。
4. 真实调通
   - 默认走当前有赞代理链路：`http://apiproxy.xiaoyifly.com/youzan-proxy`。
   - 必须记录真实返回：成功字段、错误码、权限限制、收费或套餐限制。
   - 如果接口失败，先判断是参数错误、权限问题、IP 白名单问题还是接口不存在。
5. 回填文档
   - 在 `docs/youzan` 下按“每个接口一个文档”记录：原文链接、请求参数、当前项目验证结果、验证边界。
   - 同步更新 `docs/youzan/README.md` 中的状态与结论。

## 实现约束

- 默认先做 `probe`，后做正式 `service`。
- 新接口没有真实调通前，不要在文档里写成“已验证”。
- 如果接口只是用于探路且最终没有成为正式方案，完成结论后应删除对应 probe 和文档，避免误导后续使用。
- 若已经找到更直接、已验证的正式链路，应删除中间探路接口，不保留无用代码。

## 常用检索词

- `接口英文名`，例如 `youzan.trades.sold.get`
- `业务域 + 查询`，例如 `订单 查询`、`客户 详情`、`会员 搜索`
- `业务域 + 增量`，例如 `订单 增量`、`客户 列表`
- `命名空间`，例如 `youzan.scrm`、`youzan.trade`、`youzan.crm`

## 官方入口

- 官方文档首页：`https://doc.youzanyun.com/`
- 官方 API 列表：`https://doc.youzanyun.com/list/API/`
- 官方消息列表：`https://doc.youzanyun.com/list/MSG/`
- 官方扩展点列表：`https://doc.youzanyun.com/list/EXT/`
- 官方更新公告入口：`https://doc.youzanyun.com/resource/notice-update/`

## 证据等级判定

- `已确认`：已有官方详情页，且接口名、版本、场景能直接对应当前问题。
- `较高置信`：没有拿到详情页，但已拿到官方 API 列表页、官方更新公告或官方消息列表中的明确线索。
- `未验证`：只有参考仓库代码、社区帖子、论坛问答、公开样例或间接线索。

## 输出

- 检索结论清单（接口名、版本、适用场景、证据等级）
- 原文链接与参考代码路径
- 已确认项、较高置信项、未验证项的边界说明
- 若需继续验证，给出下一步检索方向或联调建议
