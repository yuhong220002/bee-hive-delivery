# 客户id置换接口

## OpenAPI Specification

```yaml
openapi: 3.0.1
info:
  title: ''
  description: ''
  version: 1.0.0
paths:
  /api/v1/customer/relation:
    post:
      summary: 客户id置换接口
      deprecated: false
      description: 通过此接口可以使用imContactId、unionId、externalUserId中的任意一个换到另外两个id以及添加的托管账号和群聊
      tags:
        - 接口文档/企业级接口/客户接口/客户信息管理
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
                imContactId:
                  type: string
                  title: 客户imContactId
                unionId:
                  type: string
                  title: 客户unionId
                externalUserId:
                  type: string
                  title: 客户externalUserId
              x-apifox-orders:
                - imContactId
                - unionId
                - externalUserId
            example:
              imContactId: 788130****347451
              unionId: oDEUm6hPVHD0*****DZxKtszEAcQ
              externalUserId: wmrRhyBgAAvwB*****AoGkAYsUo6XzCQ
      responses:
        '200':
          description: ''
          content:
            application/json:
              schema:
                type: object
                properties:
                  errcode:
                    type: integer
                    title: 错误码
                  errmsg:
                    type: string
                    title: 错误信息
                  data:
                    type: object
                    properties:
                      orgId:
                        type: string
                        title: 企业id
                      unionId:
                        type: string
                        title: 客户unionId
                      externalUserIds:
                        type: array
                        items:
                          type: object
                          properties:
                            externalUserId:
                              type: string
                              title: 客户externalUserId
                            corpId:
                              type: string
                              title: 对应企业id
                          x-apifox-orders:
                            - externalUserId
                            - corpId
                      imContactId:
                        type: string
                        title: 客户imContactId
                      imBots:
                        type: array
                        items:
                          type: object
                          properties:
                            imBotId:
                              type: string
                              title: 客户对应imBotId
                            wxUserId:
                              type: string
                              title: 客户对应wxUserId
                          required:
                            - imBotId
                            - wxUserId
                          x-apifox-orders:
                            - imBotId
                            - wxUserId
                      wecomChatIds:
                        type: array
                        items:
                          type: string
                        title: 所在群聊
                    required:
                      - orgId
                      - unionId
                      - externalUserIds
                      - imContactId
                      - imBots
                      - wecomChatIds
                    x-apifox-orders:
                      - orgId
                      - unionId
                      - externalUserIds
                      - imContactId
                      - imBots
                      - wecomChatIds
                required:
                  - errcode
                  - errmsg
                x-apifox-orders:
                  - errcode
                  - errmsg
                  - data
              example:
                errcode: 0
                errmsg: ok
                data:
                  orgId: 646d818baf7****5124fabde
                  unionId: oDEUm6hPVHD0*****DZxKtszEAcQ
                  externalUserIds:
                    - externalUserId: wmrRhyBgAAvwBu*****oGkAYsUo6XzCQ
                      corpId: ww5ecc1****dce6e9d
                  imContactId: 788130*****47451
                  imBots:
                    - imBotId: 168885*****78438
                      wxUserId: zhangsan
                  wecomChatIds:
                    - wrrRhyBgAAt******QQhXYfuiSw_4iQg
          headers: {}
          x-apifox-name: 成功
      security: []
      x-apifox-folder: 接口文档/企业级接口/客户接口/客户信息管理
      x-apifox-status: released
      x-run-in-apifox: https://app.apifox.com/web/project/6677121/apis/api-315430863-run
components:
  schemas: {}
  securitySchemes: {}
servers: []
security: []

```
