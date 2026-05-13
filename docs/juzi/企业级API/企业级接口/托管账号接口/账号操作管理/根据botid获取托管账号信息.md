# 根据botid获取托管账号信息

## OpenAPI Specification

```yaml
openapi: 3.0.1
info:
  title: ''
  description: ''
  version: 1.0.0
paths:
  /api/v1/bot/getBotInfo:
    get:
      summary: 根据botid获取托管账号信息
      deprecated: false
      description: |
        功能说明：
        本接口可根据botid获取托管账号信息，如果存在多个企业有相同的imBotId的情况下，需要传corpId来进行查询托管账号
      tags:
        - 接口文档/企业级接口/托管账号接口/账号操作管理
      parameters:
        - name: token
          in: query
          description: 企业级token
          required: true
          example: '{{org_token}}'
          schema:
            type: string
        - name: imBotId
          in: query
          description: 托管账号的imBotId
          required: false
          example: '1688855916578438'
          schema:
            type: string
        - name: corpId
          in: query
          description: 托管账号所在的corpId
          required: false
          example: ww5ecc1acd5dce6e9d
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
                    type: integer
                  errmsg:
                    type: string
                  data:
                    type: array
                    items:
                      type: object
                      properties:
                        id:
                          type: string
                        status:
                          type: integer
                        corpId:
                          type: string
                        aiStatus:
                          type: integer
                      x-apifox-orders:
                        - id
                        - status
                        - corpId
                        - aiStatus
                required:
                  - errcode
                  - errmsg
                  - data
                x-apifox-orders:
                  - errcode
                  - errmsg
                  - data
              example:
                errcode: 0
                errmsg: string
                data:
                  - id: string
                    status: 0
                    corpId: string
                    aiStatus: 0
          headers: {}
          x-apifox-name: 成功
      security: []
      x-apifox-folder: 接口文档/企业级接口/托管账号接口/账号操作管理
      x-apifox-status: released
      x-run-in-apifox: https://app.apifox.com/web/project/6677121/apis/api-401198455-run
components:
  schemas: {}
  securitySchemes: {}
servers: []
security: []

```
