# 获取会话ai状态

## OpenAPI Specification

```yaml
openapi: 3.0.1
info:
  title: ''
  description: ''
  version: 1.0.0
paths:
  /chat/listAiWorking:
    post:
      summary: 获取会话ai状态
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
                  description: chatId，最大传100个chatId
              x-apifox-orders:
                - token
                - chatIds
              required:
                - token
                - chatIds
            example:
              token: 669dc78a7****b23e04351d6
              chatIds:
                - 685a7e04e2c02c86577568a7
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
                        description: 超出chatids最大长度
                      - value: -3
                        name: ''
                        description: 无效chat
                      - value: -4
                        name: ''
                        description: chat不在这个组里
                      - value: -5
                        name: ''
                        description: chatid不存在
                  data:
                    type: array
                    items:
                      type: object
                      properties:
                        chatId:
                          type: string
                        aiWorking:
                          type: boolean
                          description: |-
                            false为人工状态
                            true为ai状态
                      x-apifox-orders:
                        - chatId
                        - aiWorking
                required:
                  - code
                  - data
                x-apifox-orders:
                  - code
                  - data
              example:
                code: 0
                data:
                  - chatId: 685a7e04e2c02c86577568a7
                    aiWorking: false
          headers: {}
          x-apifox-name: 成功
      security: []
      x-apifox-folder: 接口文档/小组级接口/会话接口
      x-apifox-status: released
      x-run-in-apifox: https://app.apifox.com/web/project/6677132/apis/api-324247227-run
components:
  schemas: {}
  securitySchemes: {}
servers: []
security: []

```
