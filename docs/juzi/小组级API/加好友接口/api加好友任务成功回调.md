# api加好友任务成功回调

## OpenAPI Specification

```yaml
openapi: 3.0.1
info:
  title: ''
  description: ''
  version: 1.0.0
paths:
  /friend/send:
    post:
      summary: api加好友任务成功回调
      deprecated: false
      description: >-
        功能说明：

        - 本接口会将成功添加好友任务的数据进行回调

        -
        如果需要加好友事件回调，可以参考：https://apifox.com/apidoc/shared/d292e311-af7c-4a68-bfe4-416fd1d657b6/api-315430856


        ⚠重试机制：若回调请求超时，则会重试，最多5次，如果3分钟内有10个回调重试5次全部失败，则禁用回调地址30分钟。

        ⚠建议收到后回调后进行异步处理，防止处理超时导致我们重复推送。
      tags:
        - 接口文档/小组级接口/加好友接口
      parameters: []
      requestBody:
        content:
          application/json:
            schema:
              type: object
              properties:
                code:
                  type: number
                  title: 返回码
                  enum:
                    - 0
                    - 1
                  x-apifox-enum:
                    - value: 0
                      name: ''
                      description: 加好友成功
                    - value: 1
                      name: ''
                      description: 加好友失败
                data:
                  type: object
                  properties:
                    fromwxid:
                      type: string
                      title: 托管账号系统联系人id
                    fromwxName:
                      type: string
                      title: 托管账号名称
                    fromwxAvatar:
                      type: string
                      title: 托管账号头像
                    type:
                      type: number
                      title: 加好友的方式类型
                      enum:
                        - 1
                        - 2
                        - 3
                      x-apifox-enum:
                        - value: 1
                          name: ''
                          description: 手机号
                        - value: 2
                          name: ''
                          description: 群聊加好友
                        - value: 3
                          name: ''
                          description: 名片加好友
                    phoneNum:
                      description: ' type为1时存在'
                      type: string
                      title: 手机号
                    roomWxid:
                      description: type为2时存在
                      type: string
                      title: 系统群聊id
                    contactSenderWxid:
                      description: type为3时存在
                      type: string
                      title: 发名片人的系统联系人id
                    extraInfo:
                      type: string
                      title: 附加信息
                    payload:
                      type: object
                      properties:
                        avatar:
                          type: string
                          title: ' 头像'
                        name:
                          type: string
                          title: 名字
                        gender:
                          type: number
                          title: ' 性别'
                          enum:
                            - 0
                            - 1
                            - 2
                          x-apifox-enum:
                            - value: 0
                              name: ''
                              description: 未知
                            - value: 1
                              name: ''
                              description: 男
                            - value: 2
                              name: ''
                              description: 女
                        wxid:
                          type: string
                          title: 系统联系人id
                        friend:
                          description: ' 是否已经是好友'
                          type: boolean
                          title: 是否已经是好友
                      required:
                        - avatar
                        - name
                        - gender
                        - wxid
                        - friend
                      x-apifox-orders:
                        - avatar
                        - name
                        - gender
                        - wxid
                        - friend
                      title: 添加的联系人信息
                      description: 当code为0时返回
                    createTimestamp:
                      type: number
                      title: ' 任务创建时间'
                    sendTimestamp:
                      type: number
                      title: ' 好友申请发送时间'
                    token:
                      type: string
                      title: ' 小组级token'
                    message:
                      type: string
                      title: 错误信息
                      description: 当code不为0时返回
                    errorCode:
                      type: string
                      title: 错误码
                      description: 当code不为0时返回
                      enum:
                        - '0'
                        - '1'
                        - '2'
                        - '3'
                        - '4'
                        - '5'
                        - '6'
                        - '7'
                        - '8'
                        - '100'
                        - '101'
                        - '165'
                        - '166'
                        - '1003'
                      x-apifox-enum:
                        - value: '0'
                          name: ''
                          description: （已经是好友，涨粉成功）
                        - value: '1'
                          name: ''
                          description: （没有执行的结果，涨粉失败）
                        - value: '2'
                          name: ''
                          description: （手机号涨粉，找不到手机号）
                        - value: '3'
                          name: ''
                          description: （发了好友申请，搜索手机号限制）
                        - value: '4'
                          name: ''
                          description: （领到超时任务，直接返回结果）
                        - value: '5'
                          name: ''
                          description: （发了好友申请，还未通过）
                        - value: '6'
                          name: ''
                          description: （发了好友申请，出现意料以外的错误，可能是这个 bot 加不了）
                        - value: '7'
                          name: ''
                          description: （发了好友申请，添加联系人时限制）
                        - value: '8'
                          name: ''
                          description: （未知错误）
                        - value: '100'
                          name: ''
                          description: （WhatsApp 搜索限制）
                        - value: '101'
                          name: ''
                          description: （WhatsApp 添加失败）
                        - value: '165'
                          name: ''
                          description: （没有查找到好友，发送好友申请失败）
                        - value: '166'
                          name: ''
                          description: （请求太频繁）
                        - value: '1003'
                          name: ''
                          description: （加好友失败）
                    corpId:
                      type: string
                      title: 企业主体id
                  required:
                    - fromwxid
                    - fromwxName
                    - fromwxAvatar
                    - type
                    - extraInfo
                    - payload
                    - createTimestamp
                    - sendTimestamp
                    - token
                    - corpId
                  x-apifox-orders:
                    - fromwxid
                    - fromwxName
                    - fromwxAvatar
                    - type
                    - corpId
                    - phoneNum
                    - roomWxid
                    - contactSenderWxid
                    - extraInfo
                    - payload
                    - createTimestamp
                    - sendTimestamp
                    - token
                    - message
                    - errorCode
                  title: 加好友详情
              required:
                - code
                - data
              x-apifox-orders:
                - code
                - data
            example:
              code: 0
              data:
                fromwxid: 16888******78438
                fromwxName: 张三4321
                fromwxAvatar: https://qpic.cn/wwpic3az/375283_30QqeKdzQkKC_kj_1752047248/0
                extraInfo: test
                type: 1
                phoneNum: 153****0211
                createTimestamp: 1753092732086
                sendTimestamp: 1753092854675
                token: 669dc78a*****23e04351d6
                payload:
                  avatar: >-
                    http://qlogo.cn/mmhead/bVy2VQVTWzbt6h7DOt8RLLgW1O3WKurmfLQ8W7EQHIGvD2XDLyofYTaryeL9jQiadgQjb7SZPrxY/0
                  name: f2
                  gender: 0
                  wxid: 78813*****347451
                  friend: false
      responses:
        '200':
          description: ''
          content:
            application/json:
              schema:
                type: object
                properties: {}
                x-apifox-orders: []
          headers: {}
          x-apifox-name: 成功
      security: []
      x-apifox-folder: 接口文档/小组级接口/加好友接口
      x-apifox-status: released
      x-run-in-apifox: https://app.apifox.com/web/project/6677132/apis/api-315431398-run
components:
  schemas: {}
  securitySchemes: {}
servers: []
security: []

```
