# 通过成员userid获取账号botId

## OpenAPI Specification

```yaml
openapi: 3.0.1
info:
  title: ''
  description: ''
  version: 1.0.0
paths:
  /api/v1/bot/wecomUserId_to_botId:
    get:
      summary: 通过成员userid获取账号botId
      deprecated: false
      description: |-
        功能说明：
        - 本接口可以通过成员userid（wecomUserId）来获取对应成员的botid
      tags:
        - 接口文档/企业级接口/成员接口/通过成员userid获取账号botId
      parameters:
        - name: token
          in: query
          description: 企业级接口调用凭证
          required: true
          example: ' d12195ec829f4********9e79f1c0bc7'
          schema:
            type: string
        - name: wecomUserId
          in: query
          description: |-
            成员在im企业的员工id(来源于小组控制台-托管账号
            ,邮箱的格式)
          required: true
          example: zhangsan
          schema:
            type: string
        - name: corpId
          in: query
          description: 企业主体id（来源于获取企业基础信息接口返回的corpId）
          required: false
          example: ww5ec*****5dce6e9d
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
                  botId:
                    type: string
                    title: 本系统托管账号id
                  imBotId:
                    type: string
                    title: 本系统托管账号对应成员id
                required:
                  - errcode
                  - errmsg
                  - botId
                  - imBotId
                x-apifox-orders:
                  - errcode
                  - errmsg
                  - botId
                  - imBotId
                x-apifox-refs: {}
              example:
                errcode: 0
                errmsg: ok
                botId: 66a77970c*****6b879ef868
                imBotId: 168885****578438
          headers: {}
          x-apifox-name: 成功
      security: []
      x-apifox-folder: 接口文档/企业级接口/成员接口/通过成员userid获取账号botId
      x-apifox-status: released
      x-run-in-apifox: https://app.apifox.com/web/project/6677121/apis/api-315430845-run
components:
  schemas: {}
  securitySchemes: {}
servers: []
security: []

```
