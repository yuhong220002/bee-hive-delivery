# 获取会话ai状态

## OpenAPI Specification

```yaml
openapi: 3.0.1
info:
  title: ''
  description: ''
  version: 1.0.0
paths:
  /api/v2/listAiWorking:
    post:
      summary: 获取会话ai状态
      deprecated: false
      description: |
        最大支持传入 chatIds 为 100，另外对 chatIds 做了详细的校验，不同的参数错误会返回对应的错误信息，会放到 errmsg 里
      tags:
        - 接口文档/企业级接口/会话消息接口/会话接口
      parameters:
        - name: token
          in: query
          description: 企业级token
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
                chatIds:
                  type: array
                  items:
                    type: string
                  description: chatId,最多传100个
                  title: 会话chatId
              x-apifox-orders:
                - chatIds
              required:
                - chatIds
            example:
              chatIds:
                - 68104625365ca423b2fe4f1b
                - 681973df365ca423b23af0a6
                - 6819744a365ca423b23b2776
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
                    enum:
                      - 1
                      - 0
                      - -1
                      - -2
                      - -3
                      - -4
                      - -5
                      - -6
                    x-apifox-enum:
                      - value: 1
                        name: ''
                        description: 无效token
                      - value: 0
                        name: ''
                        description: 成功
                      - value: -1
                        name: ''
                        description: chatIds为空
                      - value: -2
                        name: ''
                        description: chatIds超出最大个数
                      - value: -3
                        name: ''
                        description: 无效的chatId
                      - value: -4
                        name: ''
                        description: chatId有重复
                      - value: -5
                        name: ''
                        description: chatId不存在
                      - value: -6
                        name: ''
                        description: 系统错误
                  errmsg:
                    type: string
                    title: 错误信息
                  data:
                    type: array
                    items:
                      type: object
                      properties:
                        chatId:
                          type: string
                          title: chatId
                        aiWorking:
                          type: boolean
                          title: chat状态
                          description: |-
                            true为ai状态
                            false为人工状态
                            null为无状态
                          nullable: true
                      required:
                        - chatId
                        - aiWorking
                      x-apifox-orders:
                        - chatId
                        - aiWorking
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
                  - chatId: 68104625365ca423b2fe4f1b
                    aiWorking: null
                  - chatId: 681973df365ca423b23af0a6
                    aiWorking: false
                  - chatId: 6819744a365ca423b23b2776
                    aiWorking: true
          headers: {}
          x-apifox-name: 成功
      security: []
      x-apifox-folder: 接口文档/企业级接口/会话消息接口/会话接口
      x-apifox-status: released
      x-run-in-apifox: https://app.apifox.com/web/project/6677121/apis/api-324246728-run
components:
  schemas: {}
  securitySchemes: {}
servers: []
security: []

```
