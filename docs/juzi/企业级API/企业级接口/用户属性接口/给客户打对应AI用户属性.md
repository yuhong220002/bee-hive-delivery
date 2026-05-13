# 给客户打对应AI用户属性

## OpenAPI Specification

```yaml
openapi: 3.0.1
info:
  title: ''
  description: ''
  version: 1.0.0
paths:
  /api/v2/customer/updateContactCustomAttr:
    post:
      summary: 给客户打对应AI用户属性
      deprecated: false
      description: 为指定客户设置一条 AI 用户属性的取值。
      tags:
        - 接口文档/企业级接口/用户属性接口
      parameters:
        - name: token
          in: query
          description: 企业级token
          required: true
          example: 66fe7b0b027b4*******3236c230e5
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
                  title: 托管账号id
                imContactId:
                  type: string
                  title: 客户id
                attrId:
                  type: string
                  title: 属性id
                stringValue:
                  type: string
                  title: 字符串
                numberValue:
                  type: number
                  title: 数字
                booleanValue:
                  type: boolean
                  title: 布尔
                dateValue:
                  type: integer
                  description: 传毫秒级时间戳
                  title: 时间
              x-apifox-orders:
                - imBotId
                - imContactId
                - attrId
                - stringValue
                - numberValue
                - booleanValue
                - dateValue
              required:
                - imBotId
                - imContactId
                - attrId
            examples: {}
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
                      - 1
                      - 2
                      - 400200
                      - -1
                    x-apifox-enum:
                      - value: 0
                        name: ''
                        description: 成功
                      - value: 1
                        name: ''
                        description: token 无效或缺失（invalid token）
                      - value: 2
                        name: ''
                        description: 参数非法（如找不到 bot、属性不在客户所在小组等）
                      - value: 400200
                        name: ''
                        description: 客户不存在（contact not found）
                      - value: -1
                        name: ''
                        description: 其它错误或下游失败，errmsg 为具体原因
                  errmsg:
                    type: string
                    title: 说明
                x-apifox-orders:
                  - errcode
                  - errmsg
              example:
                errcode: 0
                errmsg: ''
          headers: {}
          x-apifox-name: 成功
      security: []
      x-apifox-folder: 接口文档/企业级接口/用户属性接口
      x-apifox-status: released
      x-run-in-apifox: https://app.apifox.com/web/project/6677121/apis/api-406678673-run
components:
  schemas: {}
  securitySchemes: {}
servers: []
security: []

```
