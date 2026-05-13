# 系统wxid转换im外部联系人externalUserId

## OpenAPI Specification

```yaml
openapi: 3.0.1
info:
  title: ''
  description: ''
  version: 1.0.0
paths:
  /api/v1/customer/wxid_to_externalUserId:
    get:
      summary: 系统wxid转换im外部联系人externalUserId
      deprecated: false
      description: |-
        功能说明：
        - 本接口可以将客户的系统wxid（imcontact）转化为（externalUserId）im外部联系人id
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
        - name: wxid
          in: query
          description: 系统客户联系人id
          required: true
          example: 7881*****1369492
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
                      - -1
                      - -3
                    x-apifox-enum:
                      - value: 0
                        name: ''
                        description: 成功
                      - value: -1
                        name: ''
                        description: 查询联系人异常
                      - value: -3
                        name: ''
                        description: 未找到联系人
                  errmsg:
                    type: string
                    title: 对返回码的文本描述内容
                  externalUserId:
                    type: string
                    title: 客户的im外部联系人id
                    description: （注：不同主体下，相同客户的externalUserId也是不一样的）
                required:
                  - errcode
                  - errmsg
                  - externalUserId
                x-apifox-orders:
                  - errcode
                  - errmsg
                  - externalUserId
              example:
                errcode: 0
                errmsg: ok
                externalUserId: wmrRhyBgAAPr_******8ut-3g2KIBeuw
          headers: {}
          x-apifox-name: 成功
      security: []
      x-apifox-folder: 接口文档/企业级接口/客户接口/客户信息管理
      x-apifox-status: released
      x-run-in-apifox: https://app.apifox.com/web/project/6677121/apis/api-315430852-run
components:
  schemas: {}
  securitySchemes: {}
servers: []
security: []

```
