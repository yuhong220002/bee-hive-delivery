# 通过账号botId获取成员userid

## OpenAPI Specification

```yaml
openapi: 3.0.1
info:
  title: ''
  description: ''
  version: 1.0.0
paths:
  /api/v1/bot/botId_to_wecomUserId:
    get:
      summary: 通过账号botId获取成员userid
      deprecated: false
      description: |-
        功能说明：
        - 本接口可以实现通过账号botid来获取对应成员的userid（wecomUserId）
      tags:
        - 接口文档/企业级接口/成员接口/通过账号botId获取成员userid
      parameters:
        - name: token
          in: query
          description: 企业级接口调用凭证
          required: true
          example: d12195ec829f4********9e79f1c0bc7
          schema:
            type: string
        - name: botId
          in: query
          description: 托管账号id
          required: true
          example: 66a77970c*****6b879ef868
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
                  errcode:
                    type: number
                    title: 返回码
                    enum:
                      - 0
                      - 1
                      - -1
                    x-apifox-enum:
                      - value: 0
                        name: ''
                        description: 成功
                      - value: 1
                        name: ''
                        description: token不正确
                      - value: -1
                        name: ''
                        description: 找不到bot
                  errmsg:
                    type: string
                    title: 对返回码的文本描述内容
                  wecomUserId:
                    type: string
                    title: im员工id
                  imBotId:
                    type: string
                    title: 本系统托管账号对应成员id
                required:
                  - errcode
                  - errmsg
                  - wecomUserId
                  - imBotId
                x-apifox-orders:
                  - errcode
                  - errmsg
                  - wecomUserId
                  - imBotId
              example:
                errcode: 0
                errmsg: ok
                wecomUserId: zhangsan
                imBotId: 168885*****78438
          headers: {}
          x-apifox-name: 成功
      security: []
      x-apifox-folder: 接口文档/企业级接口/成员接口/通过账号botId获取成员userid
      x-apifox-status: released
      x-run-in-apifox: https://app.apifox.com/web/project/6677121/apis/api-315430846-run
components:
  schemas: {}
  securitySchemes: {}
servers: []
security: []

```
