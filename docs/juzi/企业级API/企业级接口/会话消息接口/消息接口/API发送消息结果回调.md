# API发送消息结果回调

## OpenAPI Specification

```yaml
openapi: 3.0.1
info:
  title: ''
  description: ''
  version: 1.0.0
paths:
  /:
    post:
      summary: API发送消息结果回调
      deprecated: false
      description: |-
        功能说明：
        - 本接口为发送消息回调接口，本接口将使用API发送消息的详情数据回调给指定的路径。

        ⚠重试机制：若回调请求超时，则会重试，最多5次，如果3分钟内有10个回调重试5次全部失败，则禁用回调地址30分钟。
        ⚠建议收到后回调后进行异步处理，防止处理超时导致我们重复推送。
        ::: highlight yellow 💡
        回调地址在 企业级 api接入配置 发消息结果回调地址
        注：此接口仅是【发送消息】接口的情况回执，仅对该接口生效
        :::
      tags:
        - 接口文档/企业级接口/会话消息接口/消息接口
      parameters: []
      requestBody:
        content:
          application/json:
            schema:
              type: object
              properties:
                "imBotId\t":
                  type: string
                  title: 托管账号对应成员的系统wxid
                "imContactId\t":
                  type: string
                  title: 客户的系统wxid
                "imRoomId\t":
                  type: string
                  title: 群聊的系统wxid
                messageType:
                  type: number
                  title: 消息的payload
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
                externalRequestId:
                  type: string
                  title: 发送消息的自定义请求id
                timestamp:
                  type: number
                  title: 回调时间戳 （毫秒）
                "sendCode\t":
                  type: integer
                  title: 错误码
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
                        - url
                        - duration
                      properties:
                        url:
                          type: string
                          title: 语音地址
                        duration:
                          type: number
                          title: 语音时长（秒）
                      required:
                        - url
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
                      title: 文本消息
                      description: 当messageType为7时
                      x-apifox-orders:
                        - text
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
                          title: 关联的公众号ID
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
                          title: 小程序id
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
                orgId:
                  type: string
                  title: 企业id
                token:
                  type: string
                requestId:
                  type: string
                botId:
                  type: string
                  title: 托管账号id
                errorCode:
                  type: integer
                  title: 错误码
                  enum:
                    - 101
                    - 102
                    - 103
                    - 104
                    - 105
                    - 106
                    - 107
                    - 108
                    - 109
                    - 150
                    - 151
                    - 152
                    - 153
                    - 154
                    - 155
                    - 156
                    - 157
                    - 158
                    - 159
                    - 160
                    - 161
                    - 162
                    - 163
                    - 164
                    - 165
                    - 166
                    - 167
                    - 168
                    - 169
                    - 170
                    - 173
                    - 201
                    - 202
                    - 204
                    - 206
                    - 250
                    - 1001
                    - 1002
                    - 1100
                    - 20001
                    - 1000999
                  x-apifox-enum:
                    - value: 101
                      name: 系统错误，请重启后稍后重试
                      description: ''
                    - value: 102
                      name: 无效的url
                      description: ''
                    - value: 103
                      name: 托管微信已掉线，请启动后重试
                      description: ''
                    - value: 104
                      name: 托管微信网络异常，请检查网络或者重启后再试
                      description: ''
                    - value: 105
                      name: 未发现群聊
                      description: ''
                    - value: 106
                      name: 未发现联系人
                      description: ''
                    - value: 107
                      name: 名片发送失败，请检查该名片是否是好友关系
                      description: ''
                    - value: 108
                      name: 小程序发送失败，请检查小程序参数是否正确
                      description: ''
                    - value: 109
                      name: 不支持的聊天类型
                      description: ''
                    - value: 150
                      name: 对联系人发送消息过于频繁被限制
                      description: ''
                    - value: 151
                      name: 对群聊发送消息过于频繁被限制
                      description: ''
                    - value: 152
                      name: 该托管账号已不在群聊中
                      description: ''
                    - value: 153
                      name: 对方已不在企业中
                      description: ''
                    - value: 154
                      name: 该托管账号没有外部联系人权限
                      description: ''
                    - value: 155
                      name: 发送文件失败
                      description: ''
                    - value: 156
                      name: 发送群公告失败
                      description: ''
                    - value: 157
                      name: 对方开启了联系人验证，你还不是他的联系人
                      description: ''
                    - value: 158
                      name: 对方将您拉黑了
                      description: ''
                    - value: 159
                      name: 对方已将您删除
                      description: ''
                    - value: 160
                      name: 该托管账号相关功能被封禁
                      description: ''
                    - value: 161
                      name: 对方无外部联系人权限
                      description: ''
                    - value: 162
                      name: 消息发送过于频繁，请稍后再试
                      description: ''
                    - value: 163
                      name: 向微信好友发消息功能已被限制使用
                      description: ''
                    - value: 164
                      name: 未开通群发权限
                      description: ''
                    - value: 165
                      name: 没有查找到好友，发送好友申请失败
                      description: ''
                    - value: 166
                      name: 请求太频繁
                      description: ''
                    - value: 167
                      name: 客户已转接给其他成员跟进，你无法继续提供服务
                      description: ''
                    - value: 168
                      name: 发送过于频繁，请稍后再试
                      description: ''
                    - value: 169
                      name: 消息发送因为包含敏感词规则被拦截 {{被拦截的词}}
                      description: ''
                    - value: 170
                      name: 该群聊已解散
                      description: ''
                    - value: 173
                      name: 文件上传失败
                      description: ''
                    - value: 201
                      name: 托管微信未完成数据同步，请稍后再试
                      description: ''
                    - value: 202
                      name: 托管微信云端客户端出错，请稍后重试
                      description: ''
                    - value: 204
                      name: 托管微信发送消息失败，请重试，如多次失败请在秒回中重启后再试
                      description: ''
                    - value: 206
                      name: 聊天对象数据加载失败
                      description: ' '
                    - value: 250
                      name: 发送过于频繁，请稍后再试
                      description: ''
                    - value: 1001
                      name: 消息发送错误，不确定消息是否发送成功，建议确认是否发送成功或重试，如多次错误，请联系客服
                      description: ''
                    - value: 1002
                      name: 消息发送超时，不确定消息是否发送成功，建议确认是否发送成功或重试，如多次超时，请联系客服
                      description: ''
                    - value: 1100
                      name: 企微层面未知原因
                      description: ''
                    - value: 20001
                      name: 企微层面通用错误
                      description: ''
                    - value: 1000999
                      name: 发送消息过于频繁，请稍后再试
                      description: ''
                messageId:
                  type: string
                  title: 消息id
                sendMessage:
                  type: string
                  title: 错误描述
                errorMsg:
                  type: string
                  title: 错误描述
              x-apifox-orders:
                - orgId
                - token
                - requestId
                - externalRequestId
                - timestamp
                - botId
                - "imBotId\t"
                - "imContactId\t"
                - "imRoomId\t"
                - messageType
                - payload
                - "sendCode\t"
                - errorCode
                - sendMessage
                - errorMsg
                - messageId
              required:
                - "imBotId\t"
                - "imRoomId\t"
                - messageType
                - timestamp
                - orgId
                - token
                - requestId
                - botId
                - messageId
            example:
              orgId: 646d818baf71*****24fabde
              token: 66fe7b0b027b42*****dfb3236c230e5
              requestId: 65a772cd0b1f68bb1b4a85b6
              externalRequestId: ''
              botId: 657fb386ad*****cdf5a5567
              imBotId: 16888****513525
              imContactId: 788130****58266
              messageType: 7
              payload:
                text: Hello World
              errorCode: 0
              sendCode: 0
              timestamp: 1705472718082
      responses:
        '200':
          description: ''
          content:
            application/json:
              schema:
                type: object
                properties:
                  errorCode:
                    type: integer
                    title: 错误码
                  errorMsg:
                    type: string
                    title: 错误描述
                required:
                  - errorCode
                  - errorMsg
                x-apifox-orders:
                  - errorCode
                  - errorMsg
          headers: {}
          x-apifox-name: 成功
      security: []
      x-apifox-folder: 接口文档/企业级接口/会话消息接口/消息接口
      x-apifox-status: released
      x-run-in-apifox: https://app.apifox.com/web/project/6677121/apis/api-315430967-run
components:
  schemas: {}
  securitySchemes: {}
servers: []
security: []

```
