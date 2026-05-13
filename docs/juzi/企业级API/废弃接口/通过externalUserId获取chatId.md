# 通过externalUserId获取chatId

## OpenAPI Specification

```yaml
openapi: 3.0.1
info:
  title: ''
  description: ''
  version: 1.0.0
paths:
  /api/v1/instantReply/getChatIdByExternalUserId:
    get:
      summary: 通过externalUserId获取chatId
      deprecated: false
      description: "\n::: highlight yellow 📌\n使用userId进行查询时，无法保证当前企业下该userId仅在一个组内托管了一次，如果以当前userId查到了不止一个托管账号，则会报错\n:::\n\n::: note\n错误码\t说明\n-1\t秒回没有绑定聚客宝\n-2\tbotUserId的bot不存在\n-3\tbotUserId存在多个机器人\n-4\tcontact不存在\n-5\tchat不存在\n\n:::"
      tags:
        - 接口文档/废弃接口
      parameters:
        - name: token
          in: query
          description: 调用接口凭证
          required: true
          example: ''
          schema:
            type: string
        - name: externalUserId
          in: query
          description: 客户的外部联系人id
          required: true
          example: ''
          schema:
            type: string
        - name: "botUserId\t"
          in: query
          description: 托管账号对应成员的企业员工userid，在系统托管账号页获取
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
                    type: number
                    title: 返回码
                  errmsg:
                    type: string
                    title: 对返回码的文本描述内容
                  chatId:
                    type: string
                    title: 联系人的chatId
                required:
                  - errcode
                  - errmsg
                  - chatId
                x-apifox-orders:
                  - errcode
                  - errmsg
                  - chatId
          headers: {}
          x-apifox-name: 成功
      security: []
      x-apifox-folder: 接口文档/废弃接口
      x-apifox-status: released
      x-run-in-apifox: https://app.apifox.com/web/project/6677121/apis/api-315431031-run
components:
  schemas: {}
  securitySchemes: {}
servers: []
security: []

```
