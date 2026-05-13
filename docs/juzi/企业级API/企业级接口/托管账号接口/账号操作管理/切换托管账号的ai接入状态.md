# 切换托管账号的ai接入状态

## OpenAPI Specification

```yaml
openapi: 3.0.1
info:
  title: ''
  description: ''
  version: 1.0.0
paths:
  /api/v2/bot/changeAiStatus:
    post:
      summary: 切换托管账号的ai接入状态
      deprecated: false
      description: imBotId和wecomUserId二选一，都传时，以imBotId为准
      tags:
        - 接口文档/企业级接口/托管账号接口/账号操作管理
      parameters:
        - name: token
          in: query
          description: 企业级token
          required: true
          example: 66fe7b0b027b4277bdadfb3236c230e5
          schema:
            type: string
      requestBody:
        content:
          application/json:
            schema:
              type: object
              properties:
                imBotId:
                  type: string
                  title: 托管账号系统id
                aiStatus:
                  type: integer
                  title: ai接入状态
                  enum:
                    - 1
                    - 2
                    - 3
                  x-apifox-enum:
                    - value: 1
                      name: ''
                      description: 不接入
                    - value: 2
                      name: ''
                      description: 仅展示智能推荐
                    - value: 3
                      name: ''
                      description: 机器人自动回复
                wecomUserId:
                  type: string
                  title: im员工id
              required:
                - aiStatus
              x-apifox-orders:
                - imBotId
                - aiStatus
                - wecomUserId
            example:
              imBotId: 168885****625700
              aiStatus: 1
              wecomUserId: zhangsan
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
                    title: 返回码
                    enum:
                      - 0
                      - 2
                      - 400
                      - 400100
                      - 4002300
                      - 4002301
                    x-apifox-enum:
                      - value: 0
                        name: ''
                        description: 成功
                      - value: 2
                        name: ''
                        description: 无效的ai状态
                      - value: 400
                        name: ''
                        description: 请求参数错误
                      - value: 400100
                        name: ''
                        description: bot未找到
                      - value: 4002300
                        name: ''
                        description: 企业可用ai数不足
                      - value: 4002301
                        name: ''
                        description: 小组可用ai数不足
                  errmsg:
                    type: string
                    title: 返回信息
                required:
                  - errcode
                  - errmsg
                x-apifox-orders:
                  - errcode
                  - errmsg
              example:
                errcode: 0
                errmsg: ok
          headers: {}
          x-apifox-name: 成功
      security: []
      x-apifox-folder: 接口文档/企业级接口/托管账号接口/账号操作管理
      x-apifox-status: released
      x-run-in-apifox: https://app.apifox.com/web/project/6677121/apis/api-324246730-run
components:
  schemas: {}
  securitySchemes: {}
servers: []
security: []

```
