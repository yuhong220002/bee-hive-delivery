# 编辑客户的im企业标签

## OpenAPI Specification

```yaml
openapi: 3.0.1
info:
  title: ''
  description: ''
  version: 1.0.0
paths:
  /api/v2/tag/mark:
    post:
      summary: 编辑客户的im企业标签
      deprecated: false
      description: |-
        功能说明：
        - 本接口基于RPA底层能力使用托管账号对指定用户新增或删除指定im企业标签
        ::: highlight yellow 📌
        add_tag和remove_tag不可同时为空。
        同一个标签组下现已支持多个标签
        :::
      tags:
        - 接口文档/企业级接口/客户接口/标签管理
      parameters:
        - name: token
          in: query
          description: 企业级接口调用凭证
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
                externalUserId:
                  type: string
                  title: im联系人id
                botUserId:
                  type: string
                  title: im员工id
                addTagId:
                  type: array
                  items:
                    type: string
                  title: 需要打上的系统标签id
                  description: 最多传10个，该标签id来源：获取底层标签列表里的tagId
                removeTagId:
                  type: array
                  items:
                    type: string
                  title: 需要删除的系统标签id
                  description: 最多传10个
                imBotId:
                  type: string
                  title: 本系统托管账号对应成员id
                  description: 和botUserId二选一
              required:
                - externalUserId
                - botUserId
                - addTagId
                - removeTagId
                - imBotId
              x-apifox-orders:
                - imBotId
                - externalUserId
                - botUserId
                - addTagId
                - removeTagId
            example:
              externalUserId: wmrRhyBgAAv******AoGkAYsUo6XzCQ
              botUserId: zhangsan
              addTagId:
                - '14073750181930262'
              removeTagId:
                - '14073750181930263'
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
                      - 400101
                      - 400100
                      - 400300
                      - 400200
                    x-apifox-enum:
                      - value: 400101
                        name: ''
                        description: 托管账号不在线
                      - value: 400100
                        name: ''
                        description: 托管账号不存在
                      - value: 400300
                        name: ''
                        description: 标签不存在
                      - value: 400200
                        name: ''
                        description: 联系人不存在
                  errmsg:
                    type: string
                    title: 对返回码的文本描述内容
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
      x-apifox-folder: 接口文档/企业级接口/客户接口/标签管理
      x-apifox-status: released
      x-run-in-apifox: https://app.apifox.com/web/project/6677121/apis/api-315430884-run
components:
  schemas: {}
  securitySchemes: {}
servers: []
security: []

```
