# 获取代理商token

## OpenAPI Specification

```yaml
openapi: 3.0.1
info:
  title: ''
  description: ''
  version: 1.0.0
paths:
  /api/v1/partner/getPartnerToken:
    get:
      summary: 获取代理商token
      deprecated: false
      description: |-

        ::: highlight yellow 💡
        代理商token过期时间为获取后的两小时，超过时间则失效，需要重新获取
        :::

        返回码含义见响应体中 `errcode` 的枚举说明。
      tags:
        - 接口文档/渠道级接口
      parameters:
        - name: partnerId
          in: query
          description: 代理商id
          required: true
          example: ''
          schema:
            type: string
        - name: secretKey
          in: query
          description: 获取token密钥
          required: true
          example: ''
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
                    title: 返回码
                    enum:
                      - 0
                      - 2
                      - -1
                    x-apifox-enum:
                      - value: 0
                        name: ''
                        description: 成功
                      - value: 2
                        name: ''
                        description: 参数非法（partnerId 或 secretKey 为空等），errmsg 含 invalid param
                      - value: -1
                        name: ''
                        description: 换取失败或下游错误，errmsg 为具体原因
                  errmsg:
                    type: string
                    title: 对返回码的说明
                  partnerToken:
                    type: string
                    title: 代理商接口调用凭证
                x-apifox-orders:
                  - errcode
                  - errmsg
                  - partnerToken
                required:
                  - errcode
                  - errmsg
                  - partnerToken
              example:
                errcode: 0
                errmsg: ok
                partnerToken: xxxxxxxxxxxxxxxx
          headers: {}
          x-apifox-name: 成功
      security: []
      x-apifox-folder: 接口文档/渠道级接口
      x-apifox-status: released
      x-run-in-apifox: https://app.apifox.com/web/project/6677121/apis/api-315431016-run
components:
  schemas: {}
  securitySchemes: {}
servers: []
security: []

```
