# im员工id发消息

## OpenAPI Specification

```yaml
openapi: 3.0.1
info:
  title: ''
  description: ''
  version: 1.0.0
paths:
  /message/sendByWecom:
    post:
      summary: im员工id发消息
      deprecated: false
      description: 需要开启API接入中的开启消息推送按钮才可以调用此API
      tags:
        - 接口文档/小组级接口/消息接口
      parameters: []
      requestBody:
        content:
          application/json:
            schema:
              type: object
              properties:
                token:
                  type: string
                  title: 小组级token
                wecomChatId:
                  type: string
                  title: im群聊id
                messageType:
                  type: integer
                  title: 消息类型
                  enum:
                    - 0
                    - 1
                    - 2
                    - 3
                    - 4
                    - 5
                    - 7
                    - 8
                    - 9
                    - 10
                  x-apifox-enum:
                    - name: ''
                      value: 0
                      description: 文本
                    - value: 1
                      name: ''
                      description: 图片
                    - value: 2
                      name: ''
                      description: 链接
                    - value: 3
                      name: ''
                      description: 文件
                    - value: 4
                      name: ''
                      description: 小程序
                    - name: ''
                      value: 5
                      description: 视频
                    - value: 7
                      name: ''
                      description: 视频号
                    - name: ''
                      value: 8
                      description: 音频
                    - value: 9
                      name: ''
                      description: 标签
                    - value: 10
                      name: ''
                      description: 位置
                payload:
                  anyOf:
                    - type: object
                      properties:
                        text:
                          type: string
                          title: 消息内容
                        quoteMessageId:
                          type: string
                          title: 被引用的消息id
                        mention:
                          type: array
                          items:
                            type: string
                          title: '@人的wxid'
                      x-apifox-orders:
                        - text
                        - quoteMessageId
                        - mention
                      description: 当messageType为0时
                      title: 文本消息
                      required:
                        - text
                    - type: object
                      properties:
                        url:
                          type: string
                          title: 图片地址
                        size:
                          type: string
                          title: 图片大小
                      x-apifox-orders:
                        - url
                        - size
                      description: 当messageType为1时
                      title: 图片消息
                      required:
                        - url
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
                        imageUrl:
                          type: string
                          title: 封面地址
                      x-apifox-orders:
                        - sourceUrl
                        - title
                        - summary
                        - imageUrl
                      title: 链接消息
                      description: 当messageType为2时
                      required:
                        - sourceUrl
                        - imageUrl
                        - summary
                        - title
                    - type: object
                      properties:
                        name:
                          type: string
                          title: 文件名
                          description: 聚合聊天展示的名字,并非用户收到的,用户收到的文件名是url里文件后缀名之前的
                        url:
                          type: string
                          title: 文件地址
                        size:
                          type: string
                          title: 文件大小
                      x-apifox-orders:
                        - name
                        - url
                        - size
                      title: 文件消息
                      description: 当messageType为3时
                      required:
                        - name
                        - url
                    - type: object
                      properties:
                        description:
                          type: string
                          title: 描述
                        pagePath:
                          type: string
                          title: 跳转地址
                        thumbUrl:
                          type: string
                          title: 封面图地址
                        title:
                          type: string
                          title: 标题
                        username:
                          type: string
                          title: 小程序id
                        iconUrl:
                          type: string
                          title: icon地址
                        appid:
                          type: string
                          title: 小程序原始id
                      x-apifox-orders:
                        - appid
                        - description
                        - pagePath
                        - thumbUrl
                        - title
                        - username
                        - iconUrl
                      title: 小程序消息
                      description: 当messageType为4时
                      required:
                        - appid
                        - username
                        - title
                        - thumbUrl
                        - pagePath
                        - description
                    - type: object
                      properties:
                        url:
                          type: string
                          title: 视频地址
                      x-apifox-orders:
                        - url
                      title: 视频消息
                      description: 当messageType为5时
                      required:
                        - url
                    - type: object
                      properties:
                        avatarUrl:
                          type: string
                          title: 头像地址
                        coverUrl:
                          type: string
                          title: 封面地址
                        description:
                          type: string
                          title: 描述
                        feedType:
                          type: string
                          title: 未知,目前固定为4
                        nickname:
                          type: string
                          title: 昵称
                        thumbUrl:
                          type: string
                          title: 缩略图地址
                        url:
                          type: string
                          title: 视频号地址
                        extras:
                          type: string
                          title: 额外信息
                      x-apifox-orders:
                        - avatarUrl
                        - coverUrl
                        - description
                        - feedType
                        - nickname
                        - thumbUrl
                        - url
                        - extras
                      title: 视频号消息
                      description: 当messageType为7时
                      required:
                        - avatarUrl
                        - url
                        - thumbUrl
                        - coverUrl
                        - nickname
                        - description
                        - feedType
                        - extras
                    - type: object
                      properties:
                        voiceUrl:
                          type: string
                          title: 语音地址
                        duration:
                          type: string
                          title: 语音时长(秒)
                      x-apifox-orders:
                        - voiceUrl
                        - duration
                      title: 语音消息
                      description: 当messageType为8时
                      required:
                        - voiceUrl
                        - duration
                    - type: object
                      properties:
                        imageUrl:
                          type: string
                          title: 图片地址
                      x-apifox-orders:
                        - imageUrl
                      title: 表情消息
                      description: 当messageType为9时
                      required:
                        - imageUrl
                    - type: object
                      properties:
                        accuracy:
                          type: string
                          title: 精确度,默认为15
                        address:
                          type: string
                          title: 地址描述
                        latitude:
                          type: string
                          title: 纬度,北纬为正数
                        longitude:
                          type: string
                          title: 经度,东经为正数
                        name:
                          type: string
                          title: 地址名
                      x-apifox-orders:
                        - accuracy
                        - address
                        - latitude
                        - longitude
                        - name
                      title: 位置消息
                      description: 当messageType为10时
                      required:
                        - accuracy
                        - name
                        - longitude
                        - latitude
                        - address
                wecomUserId:
                  type: string
                  title: im员工id
                externalUserId:
                  type: string
                  title: im联系人id
                externalRequestId:
                  type: string
                  description: 会在回调中原样带回的字段，需要保证唯一（当不唯一时报错），幂等
                corpId:
                  type: string
                  title: 企业主体id
                  description: 用来区分不同企业主体下的wecomUserId
              required:
                - token
                - messageType
                - payload
                - wecomUserId
                - externalUserId
              x-apifox-orders:
                - token
                - wecomUserId
                - wecomChatId
                - messageType
                - payload
                - externalUserId
                - externalRequestId
                - corpId
            example:
              token: 66a20affe*****44f0f111ba
              wecomUserId: zhangsan
              messageType: 0
              payload:
                text: test_text
              externalUserId: wmAyrzKAAAmfA*****sr-DBTtS8b2QW
      responses:
        '200':
          description: ''
          content:
            application/json:
              schema:
                type: object
                properties:
                  code:
                    type: integer
                    title: 返回码
                  data:
                    type: object
                    properties:
                      requestId:
                        type: string
                        title: 返回的requestId
                    required:
                      - requestId
                    x-apifox-orders:
                      - requestId
                required:
                  - code
                  - data
                x-apifox-orders:
                  - code
                  - data
              example:
                code: 0
                data:
                  requestId: 66b0ad790316950034f123c0
          headers: {}
          x-apifox-name: 成功
      security: []
      x-apifox-folder: 接口文档/小组级接口/消息接口
      x-apifox-status: released
      x-run-in-apifox: https://app.apifox.com/web/project/6677132/apis/api-315431405-run
components:
  schemas: {}
  securitySchemes: {}
servers: []
security: []

```
