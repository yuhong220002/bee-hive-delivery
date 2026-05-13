# im外部联系人externalUserId转系统wxid

## OpenAPI Specification

```yaml
openapi: 3.0.1
info:
  title: ''
  description: ''
  version: 1.0.0
paths:
  /api/v1/customer/externalUserId_to_wxid:
    get:
      summary: im外部联系人externalUserId转系统wxid
      deprecated: false
      description: |-
        功能说明：
        - 本接口可以将（externalUserId）im外部联系人id转化为客户的系统wxid（imcontact）
      tags:
        - 接口文档/企业级接口/客户接口/客户信息管理
      parameters:
        - name: token
          in: query
          description: 企业级接口调用凭证
          required: true
          example: d12195ec829f4********9e79f1c0bc7
          schema:
            type: string
        - name: externalUserId
          in: query
          description: im外部联系人id（可以通过：新-获取客户列表接口获取）
          required: true
          example: wmrRhyBg****_BkvrUu8ut-3g2KIBeuw
          schema:
            type: string
        - name: imBotId
          in: query
          description: 托管账号对应成员的系统wxid
          required: false
          example: 1688*****6578438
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
                      - -3
                    x-apifox-enum:
                      - value: 0
                        name: ''
                        description: 成功
                      - value: 1
                        name: ''
                        description: 无效token
                      - value: -1
                        name: ''
                        description: 查询联系人异常
                      - value: -3
                        name: ''
                        description: 未找到联系人
                  errmsg:
                    type: string
                    title: 对返回码的文本描述内容
                  wxid:
                    type: string
                    title: 客户的系统wxid
                required:
                  - errcode
                  - errmsg
                x-apifox-orders:
                  - errcode
                  - errmsg
                  - wxid
              example:
                errcode: 0
                errmsg: ok
                wxid: 78813*****369492
          headers: {}
          x-apifox-name: 成功
      security: []
      x-apifox-folder: 接口文档/企业级接口/客户接口/客户信息管理
      x-apifox-status: released
      x-run-in-apifox: https://app.apifox.com/web/project/6677121/apis/api-315430851-run
components:
  schemas: {}
  securitySchemes: {}
servers: []
security: []

```
