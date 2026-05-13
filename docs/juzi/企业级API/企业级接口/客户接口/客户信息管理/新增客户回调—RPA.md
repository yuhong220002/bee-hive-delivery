# 新增客户回调—RPA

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
      summary: 新增客户回调—RPA
      deprecated: false
      description: |-
        功能说明：
        - 当新增客户时，本接口会将新增的用户信息报文回调给接收方
        - 该接口为RPA底层接口，无需安装自建即可使用
        - 新增客户信息包括：客户系统ID、客户昵称、头像、性别、添加时间、外部联系人ID、被添加员工相关信息

        ⚠重试机制：若回调请求超时，则会重试，最多5次，如果3分钟内有10个回调重试5次全部失败，则禁用回调地址30分钟。
        ⚠建议收到后回调后进行异步处理，防止处理超时导致我们重复推送。
      tags:
        - 接口文档/企业级接口/客户接口/客户信息管理
      parameters: []
      responses:
        '200':
          description: ''
          content:
            application/json:
              schema:
                type: object
                properties:
                  data:
                    type: object
                    properties:
                      imContactId:
                        type: string
                        title: 客户系统id
                      name:
                        type: string
                        title: 客户昵称
                      avatar:
                        type: string
                        title: 客户头像
                      gender:
                        type: integer
                        title: 性别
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
                      createTimestamp:
                        type: number
                        title: 添加时间
                      remarkMobiles:
                        type: array
                        items:
                          type: string
                        title: 用户手机号
                        description: |-
                          当用户为新好友时该字段不返回，当好友为双向删除好友，在好友期间进行备注后，返回该字段
                          或者通过api用手机号加的好友，通过后也有该字段
                      imInfo:
                        type: object
                        properties:
                          externalUserId:
                            type: string
                            title: im联系人id
                          followUser:
                            type: object
                            properties:
                              wecomUserId:
                                type: string
                                title: im员工id
                            x-apifox-orders:
                              - wecomUserId
                            required:
                              - wecomUserId
                        x-apifox-orders:
                          - externalUserId
                          - followUser
                        required:
                          - externalUserId
                          - followUser
                      botInfo:
                        type: object
                        properties:
                          botId:
                            type: string
                            title: 账号id
                          imBotId:
                            type: string
                            title: 托管账号对应成员的系统wxid
                          name:
                            type: string
                            title: 托管账号名称
                          avatar:
                            type: string
                            title: 托管账号头像
                        x-apifox-orders:
                          - botId
                          - imBotId
                          - name
                          - avatar
                        required:
                          - botId
                          - imBotId
                          - name
                          - avatar
                    x-apifox-orders:
                      - imContactId
                      - name
                      - avatar
                      - gender
                      - createTimestamp
                      - remarkMobiles
                      - imInfo
                      - botInfo
                    required:
                      - imContactId
                      - name
                      - avatar
                      - createTimestamp
                      - imInfo
                      - botInfo
                required:
                  - data
                x-apifox-orders:
                  - data
          headers: {}
          x-apifox-name: 成功
      security: []
      x-apifox-folder: 接口文档/企业级接口/客户接口/客户信息管理
      x-apifox-status: released
      x-run-in-apifox: https://app.apifox.com/web/project/6677121/apis/api-315430856-run
components:
  schemas: {}
  securitySchemes: {}
servers: []
security: []

```
