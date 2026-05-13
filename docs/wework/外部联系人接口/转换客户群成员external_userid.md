# 转换客户群成员 external_userid

## 基本信息
| 项目 | 内容 |
| --- | --- |
| 接口名称 | `externalcontact/groupchat/get_new_external_userid` |
| 适用场景 | 将客户群成员在企业主体下的 `external_userid` 转为服务商主体下的 `external_userid` |
| 当前状态 | `已确认（需外部提供第三方/代开发 token）` |
| 接入方式 | Binarywang 当前未检索到现成高层方法，建议通过 `WxCpService#post(String url, String data)` 调官方路径 |

## 对应实现
- 当前推荐本地联调脚本：`.opencode/skills/wework-live-debug/templates/probe-wework-groupchat-get-new-external-userid.sh`
- 当前 skill 调用路径：`POST /cgi-bin/externalcontact/groupchat/get_new_external_userid`
- Binarywang 说明：当前未检索到同名高层方法，通常需要通过底层 `WxCpService#post(...)` 直调官方路径

## 作用说明
这个接口用于把客户群成员在企业主体下的 `external_userid` 转成服务商主体下的新 `external_userid`，适合群里未加好友成员的迁移和跨主体标识对齐。

## 核心参数
```json
{
  "chat_id": "wrleXrDwAATMO4tZz-XwkyTISb9TpqRQ",
  "external_userid_list": ["woleXrDwAA..."]
}
```

## 当前联调结果
- 当前已确认官方接口存在，且 `chat_id + external_userid_list` 参数组合明确
- 当前 `wework-live-debug` 只做了“缺少 service token 时直接拒绝继续”的本地校验
- 当前还没有拿到真实第三方/代开发 token，因此尚未形成成功样本

## 调用前提
- 必须使用第三方应用或代开发应用的 `access_token`
- 当前 `wework-live-debug` 不负责生成这类 token，需外部显式提供 `WEWORK_ACCESS_TOKEN`
- 群主必须在应用可见范围内
- 适用于群里未加好友成员的转换

## 官方文档
- `https://developer.work.weixin.qq.com/document/path/97063#转换客户群成员external-userid`

## 验证边界
- 当前仅确认官方接口契约和脚本入口
- 当前未检索到 Binarywang 现成高层方法名
- 当前尚未验证真实第三方/代开发 token 下的成功返回
