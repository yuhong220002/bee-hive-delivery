# 修改小组的API配置信息

## OpenAPI Specification

```yaml
openapi: 3.0.1
info:
  title: ''
  description: ''
  version: 1.0.0
paths:
  /api/v1/instantReply/mhAPI/update:
    post:
      summary: 修改小组的API配置信息
      deprecated: false
      description: |-
        功能说明：
        - 可以对指定小组的API配置进行修改
        - 配置信息：回调地址、各种信息推送开关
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
      requestBody:
        content:
          application/json:
            schema:
              type: object
              properties:
                groupId:
                  type: string
                  title: 小组id
                externalEndpoint:
                  type: string
                  title: 回调地址，用于接收小组级回调接口的地址
                relatedOnly:
                  type: boolean
                  title: 仅推送相关消息
                ignoreHello:
                  type: boolean
                  title: 忽略加好友打招呼
                sendFriendConfirm:
                  type: boolean
                  title: 发送添加新好友通知
                sentResultNotify:
                  type: boolean
                  title: 发送消息回调
                botMessage:
                  type: boolean
                  title: 推送托管账号发送消息
              required:
                - groupId
                - externalEndpoint
              x-apifox-orders:
                - groupId
                - externalEndpoint
                - relatedOnly
                - ignoreHello
                - sendFriendConfirm
                - sentResultNotify
                - botMessage
            example:
              groupId: 64758f021****f9615998f1
              externalEndpoint: https://autoxxxx-stage.xxxxx.com/api/group
              relatedOnly: false
              ignoreHello: false
              sendFriendConfirm: false
              sentResultNotify: true
              botMessage: false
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
                      botMessage:
                        type: boolean
                        title: 推送账号自己的消息
                      token:
                        type: string
                        title: 小组级token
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
                      - botMessage
                      - token
                    title: 配置数据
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
                  groupId: 64758f02*****bf9615998f1
                  groupName: ''
                  enabled: true
                  externalEndpoint: https://autoxxxxx-stage.xxxxxxxx.com/api/group
                  relatedOnly: false
                  ignoreHello: false
                  sendFriendConfirm: false
                  sentResultNotify: true
                  token: 669dc78a714*****e04351d6
                  botMessage: false
          headers: {}
          x-apifox-name: 成功
      security: []
      x-apifox-folder: 接口文档/企业级接口/成员接口/获取小组API信息
      x-apifox-status: released
      x-run-in-apifox: https://app.apifox.com/web/project/6677121/apis/api-315430848-run
components:
  schemas: {}
  securitySchemes: {}
servers: []
security: []

```
