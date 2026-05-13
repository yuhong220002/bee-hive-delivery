# 转换客户 external_userid

## 基本信息
| 项目 | 内容 |
| --- | --- |
| 接口名称 | `externalcontact/get_new_external_userid` |
| 适用场景 | 将企业主体下的外部联系人 `external_userid` 转为服务商主体下的 `external_userid` |
| 当前状态 | `已确认（需外部提供第三方/代开发 token）` |
| 接入方式 | Binarywang `WxCpExternalContactService#getNewExternalUserId(String[] externalUserIdList)` |

## 对应实现
- 当前推荐本地联调脚本：`.opencode/skills/wework-live-debug/templates/probe-wework-get-new-external-userid.sh`
- 当前 skill 调用路径：`POST /cgi-bin/externalcontact/get_new_external_userid`
- Binarywang 对应接口：`me.chanjar.weixin.cp.api.WxCpExternalContactService#getNewExternalUserId(String[] externalUserIdList)`

## 作用说明
这个接口用于把企业主体下的客户 `external_userid` 转成服务商主体下的新 `external_userid`，适合第三方应用迁移、代开发应用兼容和跨主体客户标识对齐。

## 核心参数
```json
{
  "external_userid_list": ["woleXrDwAA...", "woleXrDwBB..."]
}
```

## 当前联调结果
- 当前已确认官方接口存在，且 token 方向约束明确
- 当前 `wework-live-debug` 只做了“缺少 service token 时直接拒绝继续”的本地校验
- 当前还没有拿到真实第三方/代开发 token，因此尚未形成成功样本

## 调用前提
- 必须使用第三方应用或代开发应用的 `access_token`
- 当前 `wework-live-debug` 不负责生成这类 token，需外部显式提供 `WEWORK_ACCESS_TOKEN`
- 客户跟进人必须在应用可见范围内
- 如果第三方应用已经完成迁移，官方限制继续调用

## 官方文档
- `https://developer.work.weixin.qq.com/document/path/97063`

## 验证边界
- 当前仅确认官方接口契约、Binarywang 方法名和脚本入口
- 当前尚未验证真实第三方/代开发 token 下的成功返回
- 如果调用方已经完成迁移，官方可能拒绝继续转换
