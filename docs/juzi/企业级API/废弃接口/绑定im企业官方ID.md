# 绑定im企业官方ID

## OpenAPI Specification

```yaml
openapi: 3.0.1
info:
  title: ''
  description: ''
  version: 1.0.0
paths:
  /api/v1/groupChat/bindWxId:
    get:
      summary: 绑定im企业官方ID
      deprecated: false
      description: "错误码\t说明\n-1\t——根据token找不到有效的corp\n404\t——wxId没有找到\n500\t——调用存储过程中失败\n"
      tags:
        - 接口文档/废弃接口
      parameters:
        - name: token
          in: query
          description: 调用接口凭证
          required: true
          example: '*'
          schema:
            type: string
        - name: "jkbChatId\t"
          in: query
          description: im企业群id
          required: true
          example: ''
          schema:
            type: string
        - name: "wxId\t"
          in: query
          description: 系统群id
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
                  errmsg:
                    type: string
                    title: 对返回码的文本描述内容
                required:
                  - errcode
                  - errmsg
                x-apifox-orders:
                  - errcode
                  - errmsg
          headers: {}
          x-apifox-name: 成功
      security: []
      x-apifox-folder: 接口文档/废弃接口
      x-apifox-status: released
      x-run-in-apifox: https://app.apifox.com/web/project/6677121/apis/api-315431030-run
components:
  schemas: {}
  securitySchemes: {}
servers: []
security: []

```
