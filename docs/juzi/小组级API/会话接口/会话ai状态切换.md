# 会话ai状态切换

## OpenAPI Specification

```yaml
openapi: 3.0.1
info:
  title: ''
  description: ''
  version: 1.0.0
paths:
  /chat/setAiWorking:
    post:
      summary: 会话ai状态切换
      deprecated: false
      description: ''
      tags:
        - 接口文档/小组级接口/会话接口
      parameters: []
      requestBody:
        content:
          application/json:
            schema:
              type: object
              properties:
                token:
                  type: string
                  description: 小组级token
                chatIds:
                  type: array
                  items:
                    type: string
                  description: chatIds，最大传100个chatId
                aiWorking:
                  type: boolean
                  description: |-
                    false为转人工
                    true为转ai
              x-apifox-orders:
                - token
                - chatIds
                - aiWorking
              required:
                - token
                - chatIds
                - aiWorking
            example:
              token: 685a7e04e*****6577568a7
              chatIds:
                - 685a7e04e2c02c86577568a7
              aiWorking: true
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
                    enum:
                      - 0
                      - -1
                      - -2
                      - -3
                      - -4
                      - -5
                    x-apifox-enum:
                      - value: 0
                        name: ''
                        description: 成功
                      - value: -1
                        name: ''
                        description: chatids为空
                      - value: -2
                        name: ''
                        description: chatids超出最大长度
                      - value: -3
                        name: ''
                        description: 无效chatid
                      - value: -4
                        name: ''
                        description: chatid不在这个组里
                      - value: -5
                        name: ''
                        description: chatid不存在
                    title: 返回码
                  message:
                    type: string
                    title: 返回信息
                required:
                  - code
                x-apifox-orders:
                  - code
                  - message
          headers: {}
          x-apifox-name: 成功
      security: []
      x-apifox-folder: 接口文档/小组级接口/会话接口
      x-apifox-status: released
      x-run-in-apifox: https://app.apifox.com/web/project/6677132/apis/api-324247228-run
components:
  schemas: {}
  securitySchemes: {}
servers: []
security: []

```
