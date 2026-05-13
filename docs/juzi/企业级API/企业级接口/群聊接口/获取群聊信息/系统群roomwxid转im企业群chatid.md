# 系统群roomwxid转im企业群chatid

## OpenAPI Specification

```yaml
openapi: 3.0.1
info:
  title: ''
  description: ''
  version: 1.0.0
paths:
  /api/v1/groupChat/wxid_to_wecomChatId:
    get:
      summary: 系统群roomwxid转im企业群chatid
      deprecated: false
      description: ''
      tags:
        - 接口文档/企业级接口/群聊接口/获取群聊信息
      parameters:
        - name: token
          in: query
          description: 调用接口凭证
          required: true
          example: d12195ec829f4********9e79f1c0bc7
          schema:
            type: string
        - name: wxid
          in: query
          description: 系统群roomwxid
          required: true
          example: R:106960****7016666
          schema:
            type: string
        - name: imBotId
          in: query
          description: 托管账号id
          required: false
          example: 168885****614100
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
                        description: 无效token
                      - value: -1
                        name: ''
                        description: 未找到对应的群聊
                  errmsg:
                    type: string
                    title: 对返回码的文本描述内容
                  wecomChatId:
                    type: string
                    title: im群聊id
                required:
                  - errcode
                  - errmsg
                  - wecomChatId
                x-apifox-orders:
                  - errcode
                  - errmsg
                  - wecomChatId
              example:
                errcode: 0
                errmsg: ok
                wecomChatId: wrrRhyBgAAm-*****Odp5ZYCY98VzQ
          headers: {}
          x-apifox-name: 成功
      security: []
      x-apifox-folder: 接口文档/企业级接口/群聊接口/获取群聊信息
      x-apifox-status: released
      x-run-in-apifox: https://app.apifox.com/web/project/6677121/apis/api-315430923-run
components:
  schemas: {}
  securitySchemes: {}
servers: []
security: []

```
