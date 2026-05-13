# 服务商 external_userid 转企业主体

## 基本信息
| 项目 | 内容 |
| --- | --- |
| 接口名称 | `externalcontact/from_service_external_userid` |
| 适用场景 | 将服务商主体下的 `external_userid` 转回企业自建应用主体下的 `external_userid` |
| 当前状态 | `已打到官方接口，待真实样本复验` |
| 接入方式 | Binarywang `WxCpExternalContactService#fromServiceExternalUserid(String externalUserid, String sourceAgentId)` |

## 对应实现
- 当前推荐本地联调脚本：`.opencode/skills/wework-live-debug/templates/probe-wework-from-service-external-userid.sh`
- 当前 skill 调用路径：`POST /cgi-bin/externalcontact/from_service_external_userid`
- Binarywang 对应接口：`me.chanjar.weixin.cp.api.WxCpExternalContactService#fromServiceExternalUserid(String externalUserid, String sourceAgentId)`

## 作用说明
这个接口用于把服务商主体下的 `external_userid` 还原成企业自建应用主体下的 `external_userid`，适合自建应用与第三方应用打通客户标识时做反向映射。

## 核心参数
```json
{
  "external_userid": "服务商主体下的external_userid",
  "source_agentid": <真实第三方或代开发应用agentid>
}
```

## 当前联调结果
- 当前 `wework-live-debug` 已真实打到官方接口
- 当前样本：`external_userid=wmleXrDwAA4KfUGaAAa6ExTeWVhkgzyg`
- 当前样本 `source_agentid=100001` 返回：`40056 invalid agentid`
- 这说明脚本和路径可用，但默认样本不构成成功案例

## 调用前提
- 必须使用企业自建应用的 `access_token`
- 跟进人或群主必须同时在自建应用和源应用的可见范围内
- 当前样本 `source_agentid=100001` 已实测返回 `40056 invalid agentid`，不能视为可用默认值

## 官方文档
- `https://developer.work.weixin.qq.com/document/path/95884`

## 验证边界
- 当前只验证到“已打到官方接口并返回业务错误码”
- 当前还没有拿到真实可用的 `source_agentid` 样本，因此未形成成功返回
- 当前成功与否还依赖自建应用和源应用的可见范围是否重叠
