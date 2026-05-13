# 通过im群聊id加好友

## OpenAPI Specification

```yaml
openapi: 3.0.1
info:
  title: ''
  description: ''
  version: 1.0.0
paths:
  /addFriend/room/sendByWecom:
    post:
      summary: 通过im群聊id加好友
      deprecated: false
      description: ''
      tags:
        - 接口文档/废弃接口
      parameters: []
      requestBody:
        content:
          application/json:
            schema:
              type: object
              properties:
                token:
                  type: string
                  title: 调用接口凭证
                wecomChatId:
                  type: string
                  title: im群聊id
                externalUserId:
                  type: string
                  title: im联系人id
                remark:
                  type: string
                  title: 备注信息
                helloMsg:
                  type: string
                  title: 邀请语
                extraInfo:
                  type: string
                  title: 附加信息
                wecomUserId:
                  type: string
                  title: im员工id
              required:
                - token
                - wecomChatId
                - externalUserId
                - helloMsg
                - wecomUserId
              x-apifox-orders:
                - token
                - wecomChatId
                - externalUserId
                - remark
                - helloMsg
                - extraInfo
                - wecomUserId
            examples: {}
      responses:
        '200':
          description: ''
          content:
            application/json:
              schema:
                type: object
                properties:
                  code:
                    type: number
                    title: 返回码
                x-apifox-orders:
                  - code
                required:
                  - code
          headers: {}
          x-apifox-name: 成功
      security: []
      x-apifox-folder: 接口文档/废弃接口
      x-apifox-status: released
      x-run-in-apifox: https://app.apifox.com/web/project/6677132/apis/api-315431420-run
components:
  schemas: {}
  securitySchemes: {}
servers: []
security: []

```
