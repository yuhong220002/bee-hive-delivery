# 腾讯云短信 - SendSms 接口文档

> 来源：https://cloud.tencent.com/document/product/382/55981
> 最后更新时间：2026-04-16
> 接口版本：2021-01-11

---

## 1. 接口描述

- **接口请求域名**：`sms.tencentcloudapi.com`
- **接口名称**：SendSms
- **功能**：发送验证码、通知类短信和营销短信。支持国内短信与国际/港澳台短信。
- **默认频率限制**：3000 次/秒
- **调试入口**：[API Explorer](https://console.cloud.tencent.com/api/explorer?Product=sms&Version=2021-01-11&Action=SendSms)

---

## 2. 输入参数

> 以下仅列出接口请求参数和部分公共参数，完整公共参数列表见 [公共请求参数](https://cloud.tencent.com/document/api/382/52071)。

### 公共参数

| 参数名 | 必选 | 类型 | 描述 |
|--------|------|------|------|
| Action | 是 | String | 公共参数，本接口取值：`SendSms` |
| Version | 是 | String | 公共参数，本接口取值：`2021-01-11` |
| Region | 是 | String | 公共参数，详见产品支持的[地域列表](https://cloud.tencent.com/document/api/382/52071#.E5.9C.B0.E5.9F.9F.E5.88.97.E8.A1.A8) |

### 业务参数

| 参数名 | 必选 | 类型 | 描述 |
|--------|------|------|------|
| PhoneNumberSet.N | 是 | Array of String | 下发手机号码，采用 E.164 标准，格式为 `+[国家或地区码][手机号]`，单次请求最多支持 200 个手机号且要求全为境内或全为境外。示例：`+8618501234444`。注：发送国内短信格式还支持 `0086`、`86` 或无任何国家码的 11 位手机号。 |
| SmsSdkAppId | 是 | String | 短信 SdkAppId，在[短信控制台](https://console.cloud.tencent.com/smsv2/app-manage)添加应用后生成。示例：`1400006666` |
| TemplateId | 是 | String | 模板 ID，必须填写已审核通过的模板 ID。模板 ID 可前往 [国内短信](https://console.cloud.tencent.com/smsv2/csms-template) 或 [国际/港澳台短信](https://console.cloud.tencent.com/smsv2/isms-template) 的正文模板管理查看。示例：`1110` |
| SignName | 否 | String | 短信签名内容（UTF-8 编码），必须填写已审核通过的签名（如"腾讯云"）。**注意：发送国内短信该参数必填，填写签名内容而非签名 ID；发送国际/港澳台短信非必填。** |
| TemplateParamSet.N | 否 | Array of String | 模板参数，若无模板参数则设置为空。**注意：参数个数需与 TemplateId 对应模板的变量个数一致。** |
| ExtendCode | 否 | String | 短信码号扩展号，默认未开通，如需开通请联系腾讯云短信小助手。示例：`10` |
| SessionContext | 否 | String | 用户 session 内容，可携带用户侧 ID 等上下文信息，server 会原样返回。长度需小于 512 字节。示例：`outsid_1729495320_1011` |
| SenderId | 否 | String | 国际/港澳台短信 Sender ID。国内短信无需填写；国际/港澳台短信已申请独立 SenderId 需要填写，默认使用公共 SenderId。示例：`Qsms` |

---

## 3. 输出参数

| 参数名 | 类型 | 描述 |
|--------|------|------|
| SendStatusSet | Array of [SendStatus](#sendstatus-数据结构) | 短信发送状态 |
| RequestId | String | 唯一请求 ID，由服务端生成 |

### SendStatus 数据结构

| 参数名 | 类型 | 描述 |
|--------|------|------|
| SerialNo | String | 序列号 |
| PhoneNumber | String | 手机号码 |
| Fee | Integer | 计费条数 |
| SessionContext | String | 用户的 session 内容（原样返回） |
| Code | String | 状态码，`Ok` 表示成功 |
| Message | String | 状态描述 |
| IsoCode | String | 国家/地区码 |

---

## 4. 请求示例

### 成功示例

**请求：**

```http
POST / HTTP/1.1
Host: sms.tencentcloudapi.com
Content-Type: application/json
X-TC-Action: SendSms
<公共请求参数>
```

```json
{
    "PhoneNumberSet": [
        "+8618501234444",
        "+8618501234445"
    ],
    "SmsSdkAppId": "1400006666",
    "SignName": "腾讯云",
    "TemplateId": "1110",
    "TemplateParamSet": [
        "4370"
    ],
    "SessionContext": "outsid_1729495320_1011"
}
```

**响应：**

```json
{
    "Response": {
        "SendStatusSet": [
            {
                "SerialNo": "5000:1045710669157053657849499619",
                "PhoneNumber": "+8618501234444",
                "Fee": 1,
                "SessionContext": "outsid_1729495320_1011",
                "Code": "Ok",
                "Message": "send success",
                "IsoCode": "CN"
            },
            {
                "SerialNo": "5000:1045710669157053657849499718",
                "PhoneNumber": "+8618501234445",
                "Fee": 1,
                "SessionContext": "outsid_1729495320_1011",
                "Code": "Ok",
                "Message": "send success",
                "IsoCode": "CN"
            }
        ],
        "RequestId": "a0aabda6-cf91-4f3e-a81f-9198114a2279"
    }
}
```

### 失败示例（模板参数个数不匹配）

**请求：**

```json
{
    "PhoneNumberSet": [
        "+8618501234444",
        "+8618501234445"
    ],
    "SmsSdkAppId": "1400006666",
    "SignName": "腾讯云",
    "TemplateId": "1110",
    "TemplateParamSet": [
        "4370",
        "5"
    ],
    "SessionContext": ""
}
```

**响应：**

```json
{
    "Response": {
        "SendStatusSet": [
            {
                "SerialNo": "",
                "PhoneNumber": "+8618501234444",
                "Fee": 0,
                "SessionContext": "",
                "Code": "FailedOperation.TemplateParamSetNotMatchApprovedTemplate",
                "Message": "request content does not match the template content",
                "IsoCode": ""
            },
            {
                "SerialNo": "",
                "PhoneNumber": "+8618501234445",
                "Fee": 0,
                "SessionContext": "",
                "Code": "FailedOperation.TemplateParamSetNotMatchApprovedTemplat",
                "Message": "request content does not match the template content",
                "IsoCode": ""
            }
        ],
        "RequestId": "4e394811-9ebd-4d66-98ee-730b21c4a681"
    }
}
```

---

## 5. 错误码

### 业务错误码

| 错误码 | 描述 |
|--------|------|
| FailedOperation.ContainSensitiveWord | 短信内容中含有敏感词 |
| FailedOperation.FailResolvePacket | 请求包解析失败 |
| FailedOperation.InsufficientBalanceInSmsPackage | 套餐包余量不足 |
| FailedOperation.JsonParseFail | 解析请求包体失败 |
| FailedOperation.MarketingSendTimeConstraint | 营销短信发送时间限制（仅 8-22 点） |
| FailedOperation.PhoneNumberInBlacklist | 手机号在免打扰名单中 |
| FailedOperation.SignatureIncorrectOrUnapproved | 签名未审批或格式错误 |
| FailedOperation.TemplateIncorrectOrUnapproved | 模板未审批或内容不匹配 |
| FailedOperation.TemplateParamSetNotMatchApprovedTemplate | 请求内容与审核通过的模板不匹配 |
| FailedOperation.TemplateUnapprovedOrNotExist | 模板未审批或不存在 |
| InternalError.OtherError | 其他错误 |
| InternalError.RequestTimeException | 请求发起时间不正常（服务器时间差异超过 10 分钟） |
| InternalError.RestApiInterfaceNotExist | 不存在该 RESTAPI 接口 |
| InternalError.SendAndRecvFail | 接口超时或短信收发包超时 |
| InternalError.SigFieldMissing | 请求包体缺少 Sig 字段 |
| InternalError.SigVerificationFail | 校验 Sig 失败 |
| InternalError.Timeout | 请求下发短信超时 |
| InternalError.UnknownError | 未知错误 |
| InvalidParameterValue.ContentLengthLimit | 短信内容太长 |
| InvalidParameterValue.IncorrectPhoneNumber | 手机号格式错误 |
| InvalidParameterValue.ProhibitedUseUrlInTemplateParameter | 禁止在模板变量中使用 URL |
| InvalidParameterValue.SdkAppIdNotExist | SdkAppId 不存在 |
| InvalidParameterValue.TemplateParameterFormatError | 验证码模板参数格式错误（0-6 位纯数字） |
| InvalidParameterValue.TemplateParameterLengthLimit | 单个模板变量字符数超限 |
| LimitExceeded.AppCountryOrRegionDailyLimit | 国际/港澳台短信国家/地区日下发超限 |
| LimitExceeded.AppCountryOrRegionInBlacklist | 国家/地区不在发送限制列表中 |
| LimitExceeded.AppDailyLimit | 业务短信日下发超限 |
| LimitExceeded.AppGlobalDailyLimit | 国际/港澳台日下发超限 |
| LimitExceeded.AppMainlandChinaDailyLimit | 中国大陆日下发超限 |
| LimitExceeded.DailyLimit | 短信日下发超限（国际/港澳台） |
| LimitExceeded.DeliveryFrequencyLimit | 命中频率限制策略 |
| LimitExceeded.PhoneNumberCountLimit | 单次提交手机号超过 200 个 |
| LimitExceeded.PhoneNumberDailyLimit | 单个手机号日下发超限 |
| LimitExceeded.PhoneNumberOneHourLimit | 单个手机号 1 小时内下发超限 |
| LimitExceeded.PhoneNumberSameContentDailyLimit | 单个手机号下发相同内容超限 |
| LimitExceeded.PhoneNumberThirtySecondLimit | 单个手机号 30 秒内下发超限 |
| MissingParameter.EmptyPhoneNumberSet | 号码列表为空 |
| UnauthorizedOperation.IndividualUserMarketingSmsPermissionDeny | 个人用户无营销短信权限 |
| UnauthorizedOperation.RequestIpNotInWhitelist | 请求 IP 不在白名单中 |
| UnauthorizedOperation.RequestPermissionDeny | 请求没有权限 |
| UnauthorizedOperation.SdkAppIdIsDisabled | SdkAppId 被禁用 |
| UnauthorizedOperation.ServiceSuspendDueToArrears | 欠费停服 |
| UnauthorizedOperation.SmsSdkAppIdVerifyFail | SmsSdkAppId 校验失败 |
| UnsupportedOperation.ChineseMainlandTemplateToGlobalPhone | 国内模板不支持国际/港澳台手机号 |
| UnsupportedOperation.ContainDomesticAndInternationalPhoneNumber | 群发中同时包含国内外手机号 |
| UnsupportedOperation.GlobalTemplateToChineseMainlandPhone | 国际模板不支持国内手机号 |
| UnsupportedOperation.UnsupportedRegion | 不支持该地区短信下发 |

> 其他错误码详见 [公共错误码](https://cloud.tencent.com/document/api/382/52075#.E5.85.AC.E5.85.B1.E9.94.99.E8.AF.AF.E7.A0.81)。

---

## 6. SDK 资源

- **Java SDK**：[GitHub](https://github.com/TencentCloud/tencentcloud-sdk-java/blob/master/src/main/java/com/tencentcloudapi/sms/v20210111/SmsClient.java) / [Gitee](https://gitee.com/TencentCloud/tencentcloud-sdk-java)
- **Go SDK**：[GitHub](https://github.com/TencentCloud/tencentcloud-sdk-go/blob/master/tencentcloud/sms/v20210111/client.go)
- **Node.js SDK**：[GitHub](https://github.com/TencentCloud/tencentcloud-sdk-nodejs/blob/master/src/services/sms/v20210111/sms_client.ts)
- **Python SDK**：[GitHub](https://github.com/TencentCloud/tencentcloud-sdk-python/blob/master/tencentcloud/sms/v20210111/sms_client.py)
- **PHP SDK**：[GitHub](https://github.com/TencentCloud/tencentcloud-sdk-php)
- **命令行工具**：[Tencent Cloud CLI 3.0](https://cloud.tencent.com/document/product/440/6176)
