# 服务商id打通接口

## OpenAPI Specification

```yaml
openapi: 3.0.1
info:
  title: ''
  description: ''
  version: 1.0.0
paths:
  /api/v2/customer/transform:
    post:
      summary: 服务商id打通接口
      deprecated: false
      description: >-
        如何获取wxcropId：

        登录企微管理后台，打开 「开发者工具 - 应用程序 - 存储 - Cookie -
        https://work.weixin.qq.com」在右侧找到 「wxpay.corpid」复制它的值（1970 开头）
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
      requestBody:
        content:
          application/json:
            schema:
              type: object
              properties:
                wxCorpId:
                  type: string
                  title: 服务商id
                imBotId:
                  type: string
                  title: 托管账号对应成员的系统wxid
                imContactIds:
                  type: array
                  items:
                    type: string
                  title: 客户系统id
              required:
                - wxCorpId
                - imBotId
                - imContactIds
              x-apifox-orders:
                - wxCorpId
                - imBotId
                - imContactIds
            example:
              wxCorpId: 1970324****15309
              imBotId: 168885****929494
              imContactIds:
                - 788130****927825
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
                      - 2
                      - 400100
                      - -1
                      - -4
                      - -5
                    x-apifox-enum:
                      - value: 0
                        name: ''
                        description: 成功
                      - value: 1
                        name: ''
                        description: 无效token
                      - value: 2
                        name: ''
                        description: 无效参数
                      - value: 400100
                        name: ''
                        description: 未找到对应的bot信息
                      - value: -1
                        name: ''
                        description: 未找到联系人
                      - value: -4
                        name: ''
                        description: bot不是im类型
                      - value: -5
                        name: ''
                        description: bot不在线或未同步完数据
                  errmsg:
                    type: string
                    title: 返回信息
                  data:
                    type: array
                    items:
                      type: object
                      properties:
                        imContactId:
                          type: string
                          title: 系统联系人id
                        externalUserId:
                          type: string
                          title: '对应的服务商加密外部联系人id '
                      x-apifox-orders:
                        - imContactId
                        - externalUserId
                      required:
                        - imContactId
                        - externalUserId
                    title: id对应关系数据
                x-apifox-orders:
                  - errcode
                  - errmsg
                  - data
                required:
                  - errcode
                  - errmsg
              example:
                errcode: 0
                errmsg: ok
                data:
                  - imContactId: 78813*****110143
                    externalUserId: wmrRhyBgAA*******rT1BjTrU6q0EA
          headers: {}
          x-apifox-name: 成功
      security: []
      x-apifox-folder: 接口文档/企业级接口/客户接口/客户信息管理
      x-apifox-status: released
      x-run-in-apifox: https://app.apifox.com/web/project/6677121/apis/api-315430855-run
components:
  schemas: {}
  securitySchemes: {}
servers: []
security: []

```
