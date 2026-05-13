# 获取企业内各小组API配置信息

## OpenAPI Specification

```yaml
openapi: 3.0.1
info:
  title: ''
  description: ''
  version: 1.0.0
paths:
  /api/v1/instantReply/mhAPI/get:
    get:
      summary: 获取企业内各小组API配置信息
      deprecated: false
      description: |-
        功能说明：
        - 本接口可以实现查询企业内各个小组接入小组级API的详细情况。
        - 接入信息包括：小组ID、小组token、回调地址、配置开关情况等
      tags:
        - 接口文档/企业级接口/成员接口/获取小组API信息
      parameters:
        - name: token
          in: query
          description: 企业级接口调用凭证
          required: true
          example: d12195ec829f4********9e79f1c0bc7
          schema:
            type: string
      responses:
        '200':
          description: ''
          content:
            application/json:
              schema:
                type: object
                properties:
                  errcode:
                    type: number
                    title: 返回码
                  errmsg:
                    type: string
                    title: 对返回码的文本描述内容
                  data:
                    type: array
                    items:
                      type: object
                      properties:
                        groupId:
                          type: string
                          title: 小组id
                        groupName:
                          type: string
                          title: 小组名称
                        enabled:
                          type: boolean
                          title: 配置开关
                        externalEndpoint:
                          type: string
                          title: 回调地址
                        relatedOnly:
                          type: boolean
                          title: 仅推送相关消息
                        ignoreHello:
                          type: boolean
                          title: 忽略加好友打招呼
                        sendFriendConfirm:
                          type: boolean
                          title: 发送确认
                        sentResultNotify:
                          type: boolean
                          title: 发送结果通知
                        token:
                          type: string
                          title: 小组级调用接口凭证
                        botMessage:
                          type: boolean
                          title: 推送账号自己的消息
                      required:
                        - groupId
                        - groupName
                      x-apifox-orders:
                        - groupId
                        - groupName
                        - enabled
                        - externalEndpoint
                        - relatedOnly
                        - ignoreHello
                        - sendFriendConfirm
                        - sentResultNotify
                        - token
                        - botMessage
                    title: API配置数据
                required:
                  - errcode
                  - errmsg
                  - data
                x-apifox-orders:
                  - errcode
                  - errmsg
                  - data
              example:
                errcode: 0
                errmsg: ''
                data:
                  - groupId: 64758f0211*****9615998f1
                    groupName: test_name
                    enabled: true
                    externalEndpoint: https://auto-xxxx-stage.xxx.com/api/group
                    relatedOnly: false
                    ignoreHello: true
                    sendFriendConfirm: false
                    sentResultNotify: true
                    token: 669dc78a7******3e04351d6
                    botMessage: false
          headers: {}
          x-apifox-name: 成功
      security: []
      x-apifox-folder: 接口文档/企业级接口/成员接口/获取小组API信息
      x-apifox-status: released
      x-run-in-apifox: https://app.apifox.com/web/project/6677121/apis/api-315430847-run
components:
  schemas: {}
  securitySchemes: {}
servers: []
security: []

```
