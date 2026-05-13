# 通过联系人id获取联系人所在群聊

## OpenAPI Specification

```yaml
openapi: 3.0.1
info:
  title: ''
  description: ''
  version: 1.0.0
paths:
  /room/listByMember:
    get:
      summary: 通过联系人id获取联系人所在群聊
      deprecated: false
      description: ''
      tags:
        - 接口文档/小组级接口/群聊接口
      parameters:
        - name: token
          in: query
          description: 小组级token
          required: true
          example: 669dc78a7*****3e04351d6
          schema:
            type: string
        - name: contactWxid
          in: query
          description: 同imcontactid，联系人系统wxid
          required: true
          example: 78813****9110143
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
                  code:
                    type: integer
                    title: 返回码
                  data:
                    type: array
                    items:
                      type: object
                      properties:
                        avatarUrl:
                          type: string
                          title: 群头像
                        botId:
                          type: string
                          title: 托管账号id
                        topic:
                          type: string
                          title: 群名
                        ownerId:
                          type: string
                          title: 群主系统id
                        memberCount:
                          type: integer
                          title: 群聊人数
                        deleted:
                          type: boolean
                          title: 是否解散
                        wxid:
                          type: string
                          title: 群聊的系统wxid
                        external:
                          type: boolean
                          title: 是否外部群聊
                        wecomChatId:
                          type: string
                          title: im群聊id
                        members:
                          type: array
                          items:
                            type: object
                            properties:
                              wxid:
                                type: string
                                title: 成员系统wxid
                              nickName:
                                type: string
                                title: 成员名称
                              avatarUrl:
                                type: string
                                title: 成员头像
                              roomAlias:
                                type: string
                                title: 成员群名称
                              isFriend:
                                type: boolean
                                title: 是否和bot是好友
                              coworker:
                                type: boolean
                                title: 是否同事
                              contactType:
                                type: integer
                                title: 成员类型
                                enum:
                                  - 0
                                  - 1
                                  - 2
                                  - 3
                                x-apifox-enum:
                                  - value: 0
                                    name: ''
                                    description: 未知类型的联系人
                                  - value: 1
                                    name: ''
                                    description: 个人微信
                                  - value: 2
                                    name: ''
                                    description: 公众号
                                  - value: 3
                                    name: ''
                                    description: 企业微信
                              corporation:
                                type: string
                                title: 所属企业
                              joinTime:
                                type: integer
                                title: 加入时间
                              joinScene:
                                type: integer
                                title: 加入方式
                              inviterId:
                                type: string
                                title: 邀请人系统wxid
                            required:
                              - wxid
                              - nickName
                              - avatarUrl
                              - roomAlias
                              - isFriend
                              - coworker
                              - contactType
                              - corporation
                              - joinTime
                              - joinScene
                              - inviterId
                            x-apifox-orders:
                              - wxid
                              - nickName
                              - avatarUrl
                              - roomAlias
                              - isFriend
                              - coworker
                              - contactType
                              - corporation
                              - joinTime
                              - joinScene
                              - inviterId
                        labels:
                          type: array
                          items:
                            type: object
                            properties:
                              id:
                                type: string
                                title: 自定义标签id
                              name:
                                type: string
                                title: 自定义标签名称
                            x-apifox-orders:
                              - id
                              - name
                            required:
                              - id
                              - name
                          title: 群聊的自定义标签
                        chatId:
                          type: string
                          title: 群聊会话id
                        botInfo:
                          type: object
                          properties:
                            wxid:
                              type: string
                              title: 托管账号系统wxid
                            weixin:
                              type: string
                              title: 托管账号企业userid
                            nickName:
                              type: string
                              title: 托管账号名称
                          required:
                            - wxid
                            - weixin
                            - nickName
                          x-apifox-orders:
                            - wxid
                            - weixin
                            - nickName
                        groupId:
                          type: string
                          title: 小组id
                      required:
                        - avatarUrl
                        - botId
                        - topic
                        - ownerId
                        - memberCount
                        - deleted
                        - wxid
                        - external
                        - wecomChatId
                        - members
                        - labels
                        - chatId
                        - botInfo
                        - groupId
                      x-apifox-orders:
                        - avatarUrl
                        - botId
                        - topic
                        - ownerId
                        - memberCount
                        - deleted
                        - wxid
                        - external
                        - wecomChatId
                        - groupId
                        - members
                        - labels
                        - chatId
                        - botInfo
                required:
                  - code
                  - data
                x-apifox-orders:
                  - code
                  - data
              example:
                code: 0
                data:
                  - avatarUrl: >-
                      https://workmate.s3.cn-northwest-1.amazonaws.com.cn/room_avatar/89e8660c-9a01-4fbd-ac45-660d2b899cdf/10736005931038433.png
                    botId: 66a77970*****76b879ef868
                    topic: 群聊验证1
                    ownerId: 168885****496582
                    memberCount: 4
                    deleted: false
                    wxid: R:107360*****038433
                    external: true
                    wecomChatId: wrrRhyBgAATY*****59vKb9FZAxl-Xw
                    groupId: 64758f02111f3bf9615998f1
                    members:
                      - wxid: 168885*****78438
                        nickName: 张三1234
                        avatarUrl: >-
                          https://wework.qpic.cn/wwpic3az/5073_JRoCB_uMQJGVyJK_1750130296/0
                        roomAlias: 马云飞
                        isFriend: true
                        coworker: true
                        contactType: 3
                        corporation: 测试科技
                        joinTime: 1751872330
                        joinScene: 1
                        inviterId: 168885****496582
                    labels:
                      - id: 64e2dbb83d8086af686dffe7
                        name: 群聊标签新-2
                    chatId: 683e7dd3*****554854a30fc
                    botInfo:
                      wxid: 16888****6578438
                      weixin: zhangsan
                      nickName: 张三4321
          headers: {}
          x-apifox-name: 成功
      security: []
      x-apifox-folder: 接口文档/小组级接口/群聊接口
      x-apifox-status: released
      x-run-in-apifox: https://app.apifox.com/web/project/6677132/apis/api-315431391-run
components:
  schemas: {}
  securitySchemes: {}
servers: []
security: []

```
