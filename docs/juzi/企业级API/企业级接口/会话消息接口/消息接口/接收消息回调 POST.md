# 接收消息回调 POST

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
      summary: 接收消息回调 POST
      deprecated: false
      description: |+
        功能说明：
        - 本接口为接收消息回调，由于本系统为RPA系统，无论是用户发送消息还是托管账号发送消息，针对于底层都需要进行接收消息，所以都会触发该回调接口。

        ⚠重试机制：若回调请求超时，则会重试，最多5次，如果3分钟内有10个回调重试5次全部失败，则禁用回调地址30分钟。
        ⚠建议收到后回调后进行异步处理，防止处理超时导致我们重复推送。
        ::: highlight yellow 💡
        回调地址在 企业级 api接入配置 收消息回调地址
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
                  title: 消息发送者系统wxid
                "imRoomId\t":
                  type: string
                  title: 群聊的系统wxid
                messageType:
                  type: number
                  title: 消息的payload
                  enum:
                    - 0
                    - 1
                    - 2
                    - 3
                    - 4
                    - 5
                    - 6
                    - 7
                    - 8
                    - 9
                    - 10
                    - 11
                    - 12
                    - 13
                    - 14
                    - 15
                    - 16
                    - 17
                    - 9999
                    - 10000
                    - 10001
                    - 10002
                  x-apifox-enum:
                    - name: ''
                      value: 0
                      description: 未知
                    - name: ''
                      value: 1
                      description: 文件
                    - name: ''
                      value: 2
                      description: 语音
                    - name: ''
                      value: 3
                      description: 名片
                    - name: ''
                      value: 4
                      description: 聊天历史
                    - name: ''
                      value: 5
                      description: 表情
                    - name: ''
                      value: 6
                      description: 图片
                    - name: ''
                      value: 7
                      description: 文字
                    - name: ''
                      value: 8
                      description: 位置
                    - name: ''
                      value: 9
                      description: 小程序
                    - name: ''
                      value: 10
                      description: 钱相关
                    - name: ''
                      value: 11
                      description: 撤回消息
                    - name: ''
                      value: 12
                      description: 链接消息
                    - name: ''
                      value: 13
                      description: 视频
                    - name: ''
                      value: 14
                      description: 视频号消息
                    - name: ''
                      value: 15
                      description: 语音/视频通话
                    - name: ''
                      value: 16
                      description: 群聊接龙消息（目前无法获取具体内容）
                    - name: ''
                      value: 17
                      description: 笔记消息
                    - name: ''
                      value: 9999
                      description: 入群邀请
                    - name: ''
                      value: 10000
                      description: 系统消息
                    - value: 10001
                      name: ''
                      description: 企业微信系统消息
                    - value: 10002
                      name: ''
                      description: 应用类型消息
                orgId:
                  type: string
                  title: 企业id
                token:
                  type: string
                  title: 企业级token
                botId:
                  type: string
                  title: bot的账号id
                botUserId:
                  type: string
                  title: im企业员工userId
                chatId:
                  type: string
                  title: 对话id（表示一个bot和一个客户）
                avatar:
                  type: string
                  title: 客户或者群头像
                coworker:
                  type: boolean
                  title: 是否为内部员工
                externalUserId:
                  type: string
                  description: |-
                    当消息发送者为外部用户时，该值为外部用户的externalUserId
                    当消息发送者为企业用户时，该值为企业用户的user_id，例如zhangsan
                contactName:
                  type: string
                  title: 消息发送者姓名
                "roomWecomChatId\t":
                  type: string
                  title: im企业群聊id
                roomTopic:
                  type: string
                  title: 群名
                messageId:
                  type: string
                  title: 消息id
                isSelf:
                  type: boolean
                  title: 消息是否是托管账号自己发送的消息
                sendBy:
                  type: string
                  title: 消息发送者的系统成员id
                  description: 仅当消息为消息为托管账号发送的，且消息来源为聊天工作台手动发消息时有效
                source:
                  type: number
                  title: 消息来源，具体来源信息参考下面的枚举定义
                  enum:
                    - 0
                    - 1
                    - 2
                    - 3
                    - 4
                    - 5
                    - 6
                    - 7
                    - 8
                    - 9
                    - 11
                    - 12
                    - 13
                    - 14
                    - 15
                  x-apifox-enum:
                    - name: ''
                      value: 0
                      description: 手机推送过来的消息
                    - name: ''
                      value: 1
                      description: 聚合聊天手动发送消息
                    - name: ''
                      value: 2
                      description: 高级群发/群聊私聊sop
                    - name: ''
                      value: 3
                      description: 自动回复
                    - name: ''
                      value: 4
                      description: 创建群聊
                    - name: ''
                      value: 5
                      description: 其他机器人回复
                    - name: ''
                      value: 6
                      description: api发消息
                    - value: 7
                      name: ''
                      description: 新客户应答
                    - value: 8
                      name: ''
                      description: api群发
                    - value: 9
                      name: ''
                      description: 标签sop
                    - value: 11
                      name: ''
                      description: 多群转播
                    - value: 12
                      name: ''
                      description: 多群重播
                    - value: 13
                      name: ''
                      description: 自动结束会话
                    - value: 14
                      name: ''
                      description: 定时消息
                    - value: 15
                      name: ''
                      description: ai回复
                contactType:
                  type: number
                  title: 消息发送者的类型
                  enum:
                    - 0
                    - 1
                    - 2
                    - 3
                  x-apifox-enum:
                    - name: ''
                      value: 0
                      description: 未知类型的联系人
                    - name: ''
                      value: 1
                      description: 个人微信
                    - name: ''
                      value: 2
                      description: 公众号
                    - name: ''
                      value: 3
                      description: 企业微信
                payload:
                  anyOf:
                    - type: object
                      additionalProperties: false
                      x-apifox-orders: []
                      title: 未知
                      properties: {}
                      description: 当messageType为0时
                    - type: object
                      additionalProperties: false
                      x-apifox-orders:
                        - name
                        - fileUrl
                        - "size\t"
                      properties:
                        name:
                          type: string
                          title: 文件名
                        fileUrl:
                          type: string
                          title: 文件地址
                        "size\t":
                          type: number
                          title: 文件大小
                      required:
                        - name
                        - fileUrl
                      title: 文件消息
                      description: 当messageType为1时
                    - type: object
                      properties:
                        voiceUrl:
                          type: string
                          title: 语音文件地址
                        duration:
                          type: number
                          title: 时长
                        text:
                          type: string
                          title: 语音消息文本内容
                        md5:
                          type: string
                          title: 语音文件md5值
                      x-apifox-orders:
                        - voiceUrl
                        - duration
                        - text
                        - md5
                      required:
                        - voiceUrl
                        - duration
                        - text
                        - md5
                      title: 语音消息
                      description: 当messageType为2时
                    - type: object
                      properties:
                        avatar:
                          type: string
                          title: 头像
                        "coworker\t":
                          type: boolean
                          title: 是否为内部员工
                        friend:
                          type: boolean
                          title: 是否为好友
                        gender:
                          type: number
                          title: 性别
                          enum:
                            - 0
                            - 1
                            - 2
                          x-apifox-enum:
                            - name: ''
                              value: 0
                              description: 未知
                            - name: ''
                              value: 1
                              description: 男
                            - name: ''
                              value: 2
                              description: 女
                        wxid:
                          type: string
                          title: 名片客户系统wxid
                        name:
                          type: string
                          title: 名字
                        "type\t":
                          type: number
                          title: 类型
                          enum:
                            - 0
                            - 1
                            - 2
                            - 3
                          x-apifox-enum:
                            - name: ''
                              value: 0
                              description: 未知
                            - name: ''
                              value: 1
                              description: 个人微信
                            - name: ''
                              value: 2
                              description: 公众号
                            - name: ''
                              value: 3
                              description: 企业微信
                        weixin:
                          type: string
                          title: 微信号/企业微信(名字全拼)
                      title: 名片消息
                      description: 当messageType为3时
                      x-apifox-orders:
                        - avatar
                        - "coworker\t"
                        - friend
                        - gender
                        - wxid
                        - name
                        - "type\t"
                        - weixin
                      required:
                        - avatar
                        - "coworker\t"
                        - weixin
                        - "type\t"
                        - name
                        - wxid
                        - gender
                        - friend
                    - type: object
                      properties:
                        chatHistoryList:
                          type: array
                          items:
                            type: object
                            properties:
                              avatar:
                                type: string
                                title: 消息人头像
                              corpName:
                                type: string
                                title: 企业名称
                                description: 个人显示微信
                              message:
                                type: object
                                properties:
                                  content:
                                    type: string
                                    description: 消息内容
                                x-apifox-orders:
                                  - content
                              senderName:
                                type: string
                                title: 消息人名称
                              time:
                                type: string
                                title: 消息时间
                              type:
                                type: string
                                title: 消息类型
                            x-apifox-orders:
                              - avatar
                              - corpName
                              - message
                              - senderName
                              - time
                              - type
                            required:
                              - time
                              - type
                          title: 历史消息列表
                      title: 聊天历史消息
                      description: 当messageType为4时
                      x-apifox-orders:
                        - chatHistoryList
                    - type: object
                      properties:
                        "imageUrl\t":
                          type: string
                          title: 表情地址
                      x-apifox-orders:
                        - "imageUrl\t"
                      title: 表情消息
                      description: 当messageType为5时
                      required:
                        - "imageUrl\t"
                    - type: object
                      properties:
                        imageUrl:
                          type: string
                          title: 压缩图片地址
                        size:
                          type: number
                          title: 图片大小
                          description: 单位是B
                        artwork:
                          type: object
                          properties: {}
                          title: 原图数据
                          x-apifox-orders: []
                        artwork.height:
                          type: number
                          title: 原图高
                        artwork.width:
                          type: string
                          title: 原图宽
                      title: 图片消息
                      description: 当messageType为6时
                      x-apifox-orders:
                        - imageUrl
                        - size
                        - artwork
                        - artwork.height
                        - artwork.width
                      required:
                        - imageUrl
                        - artwork.width
                        - artwork.height
                    - type: object
                      properties:
                        "text\t":
                          type: string
                          title: 消息内容
                        mention:
                          type: array
                          items:
                            type: string
                          title: 被@的人的wxid
                        quoteMessage:
                          type: object
                          properties:
                            content:
                              type: object
                              properties:
                                mention:
                                  type: array
                                  items:
                                    type: string
                                  title: 被@的人的wxid
                                text:
                                  type: string
                                  title: 被引用消息
                              x-apifox-orders:
                                - mention
                                - text
                              required:
                                - mention
                                - text
                            messageId:
                              type: string
                              title: 被引用消息id
                            nickname:
                              type: string
                              title: 被引用消息人员昵称
                            timestamp:
                              type: integer
                              title: 时间戳
                            type:
                              type: integer
                              title: 被引用消息类型
                            wxid:
                              type: string
                              title: 被引用人系统id
                          x-apifox-orders:
                            - content
                            - messageId
                            - nickname
                            - timestamp
                            - type
                            - wxid
                          required:
                            - content
                            - messageId
                            - nickname
                            - timestamp
                            - wxid
                            - type
                          title: 引用消息类型
                      title: 文本消息
                      description: 当messageType为7时
                      x-apifox-orders:
                        - "text\t"
                        - mention
                        - quoteMessage
                      required:
                        - "text\t"
                    - type: object
                      properties:
                        accuracy:
                          type: number
                          title: 精确度 默认为15
                        latitude:
                          type: string
                          title: 维度，北纬为正数
                        longitude:
                          type: string
                          title: 经度，东经为正数
                        address:
                          type: string
                          title: 地址描述
                        name:
                          type: string
                          title: 地址名
                      title: 位置消息
                      description: 当messageType为8时
                      x-apifox-orders:
                        - accuracy
                        - latitude
                        - longitude
                        - address
                        - name
                    - type: object
                      properties:
                        nickname:
                          type: string
                          title: 封面图url
                        "url\t":
                          type: string
                          title: 视频号地址
                        appid:
                          type: string
                          title: 关联的公众号ID
                          description: 类似这种格式"gh_7a5c4141778f@app"
                        description:
                          type: string
                          title: 小程序描述
                        pagePath:
                          type: string
                          title: 跳转路径
                        "thumbKey\t":
                          type: string
                          title: 封面图加密数据
                        title:
                          type: string
                          title: 小程序标题
                        username:
                          type: string
                          title: 小程序ID
                          description: 类似这种格式"wxaf35009675aa0b2a"
                        iconUrl:
                          type: string
                          title: icon地址
                      title: 小程序消息
                      description: 当messageType为9时
                      x-apifox-orders:
                        - appid
                        - description
                        - pagePath
                        - "thumbKey\t"
                        - nickname
                        - title
                        - "url\t"
                        - username
                        - iconUrl
                      required:
                        - appid
                        - pagePath
                        - description
                        - username
                        - "url\t"
                        - title
                    - type: object
                      properties:
                        content:
                          type: string
                          title: 消息内容转成字符串
                      title: 钱相关消息
                      description: 当messageType为10时
                      x-apifox-orders:
                        - content
                      required:
                        - content
                    - type: object
                      properties:
                        content:
                          type: string
                          title: 撤回消息的messageId
                      title: 撤回消息
                      description: 当messageType为11时
                      x-apifox-orders:
                        - content
                      required:
                        - content
                    - type: object
                      properties:
                        title:
                          type: string
                          title: 标题
                        description:
                          type: string
                          title: 描述
                        url:
                          type: string
                          title: 跳转链接
                        thumbnailUrl:
                          type: string
                          title: 封面图片
                      title: 链接消息
                      description: 当messageType为12时
                      x-apifox-orders:
                        - title
                        - description
                        - url
                        - thumbnailUrl
                      required:
                        - title
                        - description
                        - url
                        - thumbnailUrl
                    - type: object
                      properties:
                        videoUrl:
                          type: string
                          title: 视频地址
                        duration:
                          type: number
                          title: 视频时长
                        thumbnailUrl:
                          type: string
                          title: 封面图地址
                        size:
                          type: string
                          title: 视频文件的大小
                      title: 视频消息
                      description: 当messageType为13时
                      x-apifox-orders:
                        - videoUrl
                        - duration
                        - thumbnailUrl
                        - size
                      required:
                        - videoUrl
                    - type: object
                      properties:
                        roomTopic:
                          type: string
                          title: 群名
                        "avatarUrl\t":
                          type: string
                          title: 群头像
                        invitaterName:
                          type: string
                          title: 邀请者名字
                        inviteModelId:
                          type: string
                          title: 邀请者记录id
                        inviteStatus:
                          type: number
                          title: 邀请状态
                          enum:
                            - 0
                            - 1
                            - 2
                          x-apifox-enum:
                            - name: ''
                              value: 0
                              description: 已发送
                            - name: ''
                              value: 1
                              description: 成功
                            - name: ''
                              value: 2
                              description: 失败
                      title: 入群邀请
                      description: 当messageType为9999时
                      x-apifox-orders:
                        - roomTopic
                        - "avatarUrl\t"
                        - invitaterName
                        - inviteModelId
                        - inviteStatus
                      required:
                        - roomTopic
                        - invitaterName
                        - "avatarUrl\t"
                    - type: object
                      properties:
                        type:
                          type: number
                          enum:
                            - 5
                            - 6
                          title: "\t类型"
                          x-apifox-enum:
                            - name: ''
                              value: 5
                              description: RECALL_MESSAGE_FAILED
                            - name: ''
                              value: 6
                              description: ROOM_JOIN_MEMBER
                        subPayload:
                          type: object
                          properties: {}
                          x-apifox-orders: []
                          title: 详情
                        RecallFailedPayload.messageId:
                          type: string
                          title: 消息id
                        RoomJoinMemberPayload.memberNames:
                          type: array
                          items:
                            type: string
                          title: 入群联系人名字
                        RoomJoinMemberPayload.inviterName:
                          type: string
                          title: 邀请者姓名
                      title: 系统消息
                      description: 当messageType为10000时
                      x-apifox-orders:
                        - type
                        - subPayload
                        - RecallFailedPayload.messageId
                        - RoomJoinMemberPayload.memberNames
                        - RoomJoinMemberPayload.inviterName
                      required:
                        - type
                        - subPayload
                    - type: object
                      properties:
                        wechatSystemPayloadType:
                          type: number
                          enum:
                            - 0
                            - 1
                            - 2
                          x-apifox-enum:
                            - name: ''
                              value: 0
                              description: 入群
                            - name: ''
                              value: 1
                              description: 离群
                            - name: ''
                              value: 2
                              description: 群名称变更
                          description: 当wechatSystemPayloadType类型不同时,对应的subPayload也不同
                        subPayload--0:
                          type: object
                          properties:
                            inviteeList:
                              type: array
                              items:
                                type: object
                                properties:
                                  wxid:
                                    type: string
                                    title: 被邀请人系统wxid
                                  isSelf:
                                    type: string
                                    title: 是否是bot自己
                                  displayName:
                                    type: string
                                    title: 展示名称
                                  unionId:
                                    type: string
                                    title: 被邀请人unionId
                                  externalUserId:
                                    type: string
                                    title: 被邀请人企微id
                                x-apifox-orders:
                                  - wxid
                                  - isSelf
                                  - displayName
                                  - unionId
                                  - externalUserId
                                required:
                                  - wxid
                                  - unionId
                                  - displayName
                                  - isSelf
                                  - externalUserId
                              title: 被邀请者信息
                            inviter:
                              type: object
                              properties:
                                displayName:
                                  type: string
                                  title: 展示名称
                                wxid:
                                  type: string
                                  title: 邀请人wxid
                                isSelf:
                                  type: string
                                  title: 是否是bot自己
                              x-apifox-orders:
                                - displayName
                                - wxid
                                - isSelf
                              required:
                                - displayName
                                - isSelf
                                - wxid
                              title: 邀请者信息
                            timestamp:
                              type: integer
                              title: 时间戳
                          x-apifox-orders:
                            - inviteeList
                            - inviter
                            - timestamp
                          title: 入群
                          required:
                            - inviteeList
                            - inviter
                            - timestamp
                        subPayload--1:
                          type: object
                          properties:
                            leaverList:
                              type: array
                              items:
                                type: object
                                properties:
                                  displayName:
                                    type: string
                                    title: 展示名称
                                  wxid:
                                    type: string
                                    title: 离群人wxid
                                  isSelf:
                                    type: string
                                    title: 是否bot自己
                                x-apifox-orders:
                                  - displayName
                                  - wxid
                                  - isSelf
                                required:
                                  - displayName
                                  - wxid
                                  - isSelf
                              title: 离群人信息
                            remover:
                              type: object
                              properties:
                                displayName:
                                  type: string
                                  title: 展示名称
                                wxid:
                                  type: string
                                  title: 踢人wxid
                                isSelf:
                                  type: string
                                  title: 是否bot自己
                              x-apifox-orders:
                                - displayName
                                - wxid
                                - isSelf
                              title: 踢人者信息
                              required:
                                - displayName
                                - isSelf
                                - wxid
                            timestamp:
                              type: integer
                              title: 时间戳
                          x-apifox-orders:
                            - leaverList
                            - remover
                            - timestamp
                          title: 离群
                          required:
                            - leaverList
                            - timestamp
                            - remover
                        subPayload--2:
                          type: object
                          properties:
                            oldTopic:
                              type: string
                              title: 旧名称
                            newTopic:
                              type: string
                              title: 新名称
                            changer:
                              type: object
                              properties:
                                displayName:
                                  type: string
                                  title: 展示名称
                                wxid:
                                  type: string
                                  title: 修改人wxid
                                isSelf:
                                  type: string
                                  title: 是否是bot自己
                              x-apifox-orders:
                                - displayName
                                - wxid
                                - isSelf
                              title: 修改人信息
                              required:
                                - displayName
                                - isSelf
                                - wxid
                            timestamp:
                              type: integer
                              title: 时间戳
                          x-apifox-orders:
                            - oldTopic
                            - newTopic
                            - changer
                            - timestamp
                          title: 修改群名称
                          required:
                            - oldTopic
                            - timestamp
                            - changer
                            - newTopic
                      title: 企微系统消息
                      description: 当messageType为10001时
                      x-apifox-orders:
                        - wechatSystemPayloadType
                        - subPayload--0
                        - subPayload--1
                        - subPayload--2
                      required:
                        - wechatSystemPayloadType
                        - subPayload--0
                        - subPayload--2
                        - subPayload--1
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
                        extras:
                          type: string
                          title: 未知，请使用收到的字段信息
                        feedType:
                          type: number
                          title: 未知，固定为4
                        nickname:
                          type: string
                          title: 昵称
                        objectId:
                          type: string
                        objectNonceId:
                          type: string
                        thumbUrl:
                          type: string
                          title: 缩率图地址
                        url:
                          type: string
                          title: 视频号地址
                      x-apifox-orders:
                        - avatarUrl
                        - coverUrl
                        - description
                        - extras
                        - feedType
                        - nickname
                        - objectId
                        - objectNonceId
                        - thumbUrl
                        - url
                      title: 视频号消息
                      required:
                        - avatarUrl
                        - coverUrl
                        - description
                        - extras
                        - feedType
                        - nickname
                        - objectId
                        - objectNonceId
                        - thumbUrl
                        - url
                      description: 当messageType为14时
                    - type: object
                      properties:
                        content:
                          type: string
                          title: 通话记录内容描述
                        text:
                          type: string
                          title: 通话记录的文本描述信息
                        callType:
                          type: string
                          title: 通话类型
                          enum:
                            - '1'
                            - '2'
                          x-apifox-enum:
                            - value: '1'
                              name: ''
                              description: 语音通话
                            - value: '2'
                              name: ''
                              description: 视频通话
                        callStatus:
                          type: string
                          title: 通话状态
                          enum:
                            - '0'
                            - '1'
                            - '2'
                            - '3'
                            - '4'
                            - '5'
                          x-apifox-enum:
                            - value: '0'
                              name: ''
                              description: 未知状态
                            - value: '1'
                              name: ''
                              description: 已取消（主叫方取消）
                            - value: '2'
                              name: ''
                              description: 已拒绝（被叫方拒绝）
                            - value: '3'
                              name: ''
                              description: 未接听
                            - value: '4'
                              name: ''
                              description: 通话中
                            - value: '5'
                              name: ''
                              description: 已结束
                        callLength:
                          type: string
                          title: 通话时长（秒）
                      x-apifox-orders:
                        - content
                        - text
                        - callType
                        - callStatus
                        - callLength
                      title: 通话记录消息
                      description: 当messageType为15时
                      required:
                        - content
                        - text
                        - callType
                        - callStatus
                        - callLength
                  title: 消息内容
                customerExternalUserId:
                  type: string
                  description: >-
                    如果是私聊，这个字段就是对应客户的externalUserId

                    如果是群聊，这个字段就是外部客户的externalUserId或企业用户的userid（根据消息发送者来判断），bot在群聊里发消息时没有这个字段
                groupId:
                  type: string
                  title: 小组ID
                contactCorpName:
                  type: string
                  title: 消息发送者的企业名称
                timestamp:
                  type: string
                  title: 对应消息的时间戳
              x-apifox-orders:
                - orgId
                - groupId
                - token
                - botId
                - "imBotId\t"
                - botUserId
                - chatId
                - avatar
                - coworker
                - "imContactId\t"
                - "imRoomId\t"
                - "roomWecomChatId\t"
                - roomTopic
                - messageId
                - isSelf
                - sendBy
                - source
                - externalUserId
                - customerExternalUserId
                - contactName
                - contactType
                - messageType
                - payload
                - contactCorpName
                - timestamp
              required:
                - "imBotId\t"
                - messageType
                - contactType
                - avatar
                - chatId
                - botUserId
                - botId
                - token
                - orgId
                - contactName
                - groupId
                - contactCorpName
                - timestamp
            example:
              orgId: 646d818ba*****75124fabde
              groupId: 64758f02111f3bf9615998f1
              token: 66fe7b0b027b4******dfb3236c230e5
              botId: 66a77970c98****879ef868
              imBotId: 1688855****8438
              botUserId: zhangsan
              chatId: 6810a6fe3*****3b224a13d
              avatar: >-
                https://wx.qlogo.cn/mmhead/eHEMOF2hOemjL4zQT7rQgicicRibAM6T7RveG2diasqXXNFNFACYibicPf5Ygds0GvpVXLq2CntjP0gfo/0
              imContactId: 788130*****10143
              externalUserId: wmrRhyBgAAT2*****BFhZyYxB_FF3Q
              customerExternalUserId: wmrRhyBgAAT2T*****FhZyYxB_FF3Q
              contactName: f
              contactType: 1
              messageId: 9e0c1214c1889db8e928da64540a3f2e
              source: 0
              timestamp: 1752050339960
              messageType: 7
              payload:
                pureText: 测试一下
                text: 测试一下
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
                required:
                  - errcode
                  - errmsg
                x-apifox-orders:
                  - errcode
                  - errmsg
          headers: {}
          x-apifox-name: 成功
      security: []
      x-apifox-folder: 接口文档/企业级接口/会话消息接口/消息接口
      x-apifox-status: released
      x-run-in-apifox: https://app.apifox.com/web/project/6677121/apis/api-315430968-run
components:
  schemas: {}
  securitySchemes: {}
servers: []
security: []

```
