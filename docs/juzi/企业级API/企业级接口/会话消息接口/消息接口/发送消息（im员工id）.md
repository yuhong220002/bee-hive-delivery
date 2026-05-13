# 发送消息（im员工id）

## OpenAPI Specification

```yaml
openapi: 3.0.1
info:
  title: ''
  description: ''
  version: 1.0.0
paths:
  /api/v2/message/sendByWecom:
    post:
      summary: 发送消息（im员工id）
      deprecated: false
      description: >-
        功能说明：

        - 本接口可以通过im企业id发送消息

        - externalUserId、wecomChatId和coworkerWecomUserId至少有一个不为空，如果同时有值，优先级为
        externalUserId、wecomChatId、coworkerWecomUserId
      tags:
        - 接口文档/企业级接口/会话消息接口/消息接口
      parameters:
        - name: token
          in: query
          description: 企业级token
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
                wecomChatId:
                  type: string
                  description: im群聊id
                messageType:
                  type: integer
                  enum:
                    - 1
                    - 2
                    - 5
                    - 6
                    - 7
                    - 8
                    - 9
                    - 12
                    - 13
                    - 14
                  x-apifox-enum:
                    - name: ''
                      value: 1
                      description: 文件消息
                    - name: ''
                      value: 2
                      description: 语音消息
                    - name: ''
                      value: 5
                      description: 表情消息
                    - name: ''
                      value: 6
                      description: 图片消息
                    - name: ''
                      value: 7
                      description: 文字消息
                    - name: ''
                      value: 8
                      description: 位置消息
                    - name: ''
                      value: 9
                      description: 小程序消息
                    - name: ''
                      value: 12
                      description: 链接消息
                    - name: ''
                      value: 13
                      description: 视频消息
                    - name: ''
                      value: 14
                      description: 视频号消息
                payload:
                  anyOf:
                    - type: object
                      additionalProperties: false
                      x-apifox-orders:
                        - name
                        - "url\t"
                        - size
                      title: 文件消息
                      properties:
                        name:
                          type: string
                          title: 文件名
                          description: 注意：这个文件名需要带后缀，是什么类型的文件就带什么后缀，例如xx.pdf
                        "url\t":
                          type: string
                          title: 文件地址
                        size:
                          type: number
                          title: 文件大小
                      required:
                        - name
                        - "url\t"
                      description: 当messageType为1时
                    - type: object
                      additionalProperties: false
                      x-apifox-orders:
                        - voiceUrl
                        - duration
                      properties:
                        duration:
                          type: integer
                          title: 语音时长（秒）
                        voiceUrl:
                          type: string
                          title: 语音地址
                      required:
                        - voiceUrl
                      title: 语音消息
                      description: 当messageType为2时
                    - type: object
                      properties:
                        imageUrl:
                          type: string
                          title: 图片地址
                      x-apifox-orders:
                        - imageUrl
                      required:
                        - imageUrl
                      title: 表情消息
                      description: 当messageType为5时
                    - type: object
                      properties:
                        "url\t":
                          type: string
                          title: 图片地址
                        size:
                          type: number
                          title: 图片大小
                      title: 图片消息
                      description: 当messageType为6时
                      x-apifox-orders:
                        - "url\t"
                        - size
                      required:
                        - "url\t"
                    - type: object
                      properties:
                        text:
                          type: string
                          title: 消息内容
                        mention:
                          type: array
                          items:
                            type: string
                          title: '@人的wxid列表, @all 可以@所有人'
                        quoteMessageId:
                          type: string
                          title: 被引用的消息id
                      title: 文本消息
                      description: 当messageType为7时
                      x-apifox-orders:
                        - text
                        - quoteMessageId
                        - mention
                      required:
                        - text
                    - type: object
                      properties:
                        "accuracy\t":
                          type: number
                          title: 精确度 默认为15
                        address:
                          type: string
                          title: 地址描述
                        "latitude\t":
                          type: number
                          title: 维度，北纬为正数
                        "longitude\t":
                          type: number
                          title: 经度，东经为正数
                        "name\t":
                          type: string
                          title: 地址名
                      x-apifox-orders:
                        - "accuracy\t"
                        - address
                        - "latitude\t"
                        - "longitude\t"
                        - "name\t"
                      title: 位置消息
                      description: 当messageType为8时
                      required:
                        - "accuracy\t"
                        - "longitude\t"
                        - "latitude\t"
                        - address
                        - "name\t"
                    - type: object
                      properties:
                        appId:
                          type: string
                          title: 小程序原始ID
                        "description\t":
                          type: string
                          title: 描述
                        pagePath:
                          type: string
                          title: 跳转地址
                        "thumbUrl\t":
                          type: string
                          title: 封面图地址
                        "title\t":
                          type: string
                          title: 标题
                        username:
                          type: string
                          title: 小程序ID
                        iconUrl:
                          type: string
                          title: icon地址
                      title: 小程序消息
                      description: 当messageType为9时
                      x-apifox-orders:
                        - appId
                        - "description\t"
                        - pagePath
                        - "thumbUrl\t"
                        - "title\t"
                        - username
                        - iconUrl
                      required:
                        - appId
                        - username
                        - "title\t"
                        - "thumbUrl\t"
                        - pagePath
                        - "description\t"
                    - type: object
                      properties:
                        sourceUrl:
                          type: string
                          title: 跳转地址
                        title:
                          type: string
                          title: 标题
                        summary:
                          type: string
                          title: 描述
                        "imageUrl\t":
                          type: string
                          title: 封面地址
                      title: 链接消息
                      description: 当messageType为12时
                      x-apifox-orders:
                        - sourceUrl
                        - title
                        - summary
                        - "imageUrl\t"
                      required:
                        - sourceUrl
                        - "imageUrl\t"
                        - summary
                        - title
                    - type: object
                      properties:
                        url:
                          type: string
                          title: 视频地址
                      title: 视频消息
                      description: 当messageType为13时
                      x-apifox-orders:
                        - url
                      required:
                        - url
                    - type: object
                      properties:
                        "avatarUrl\t":
                          type: string
                          title: 头像地址
                        coverUrl:
                          type: string
                          title: 封面地址
                        "description\t":
                          type: string
                          title: 描述
                        "feedType\t":
                          type: number
                          title: 未知, 目前固定为4
                        nickname:
                          type: string
                          title: 昵称
                        "thumbUrl\t":
                          type: string
                          title: 缩略图地址
                        "url\t":
                          type: string
                          title: 视频号地址
                        extras:
                          type: string
                          title: 未知, 请使用收到的字段信息
                      title: 视频号消息
                      description: 当messageType为14时
                      x-apifox-orders:
                        - "avatarUrl\t"
                        - coverUrl
                        - "description\t"
                        - "feedType\t"
                        - nickname
                        - "thumbUrl\t"
                        - "url\t"
                        - extras
                      required:
                        - "avatarUrl\t"
                        - nickname
                        - "feedType\t"
                        - "description\t"
                        - coverUrl
                        - extras
                        - "url\t"
                        - "thumbUrl\t"
                  title: 消息内容
                wecomUserId:
                  type: string
                  description: im员工id
                coworkerWecomUserId:
                  type: string
                  description: 目标内部联系人的wecomUserId
                externalUserId:
                  type: string
                  description: im联系人id
                isAnnouncement:
                  type: string
                  description: 是否群公告
                isAtAll:
                  type: boolean
                  description: 是否艾特所有人
                corpId:
                  type: string
                  description: 员工对应的企业id
                externalRequestId:
                  type: string
                  description: 会在回调中原样带回的字段，需要保证唯一（当不唯一时报错），两月内幂等
              required:
                - messageType
                - payload
                - wecomUserId
              x-apifox-orders:
                - externalRequestId
                - wecomUserId
                - corpId
                - wecomChatId
                - externalUserId
                - coworkerWecomUserId
                - messageType
                - payload
                - isAnnouncement
                - isAtAll
            example:
              externalUserId: wmrRhyBgAAv******AoGkAYsUo6XzCQ
              messageType: 7
              payload:
                text: test_message
              wecomUserId: zhangsan
      responses:
        '200':
          description: ''
          content:
            application/json:
              schema:
                type: object
                properties:
                  requestId:
                    type: string
                    title: 本次发送消息的请求id
                  errmsg:
                    type: string
                    title: 错误描述
                  errcode:
                    type: integer
                    title: 错误码
                x-apifox-orders:
                  - errcode
                  - errmsg
                  - requestId
                required:
                  - errcode
                  - errmsg
              example:
                errcode: 0
                errmsg: ok
                requestId: 6869160a735380222ef0a42d
          headers: {}
          x-apifox-name: 成功
      security: []
      x-apifox-folder: 接口文档/企业级接口/会话消息接口/消息接口
      x-apifox-status: released
      x-run-in-apifox: https://app.apifox.com/web/project/6677121/apis/api-315430971-run
components:
  schemas: {}
  securitySchemes: {}
servers: []
security: []

```
