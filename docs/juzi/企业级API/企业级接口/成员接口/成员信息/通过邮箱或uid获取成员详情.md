# 通过邮箱或uid获取成员详情

## OpenAPI Specification

```yaml
openapi: 3.0.1
info:
  title: ''
  description: ''
  version: 1.0.0
paths:
  /api/v2/user/detail:
    get:
      summary: 通过邮箱或uid获取成员详情
      deprecated: false
      description: |-
        功能说明：
        - 此接口用于通过员工邮箱或uid获取员工详情信息
        - 接口请求时“email”和“uid”字段任选其一上传；
        - 同时传值时，以uid为准进行数据查询
      tags:
        - 接口文档/企业级接口/成员接口/成员信息
      parameters:
        - name: token
          in: query
          description: 企业级调用接口凭证
          required: true
          example: d12195ec829f4********9e79f1c0bc7
          schema:
            type: string
        - name: email
          in: query
          description: 员工邮箱，只能查询出未离职的员工信息
          required: false
          example: test@163.com
          schema:
            type: string
        - name: uid
          in: query
          description: 系统员工id（来源于：获取企业员工列表接口的返回值）
          required: false
          example: 646d818b*****175124fabdd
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
                    x-apifox-enum:
                      - value: 0
                        name: ''
                        description: 成功
                      - value: -1
                        name: ''
                        description: “email”和“uid”都为空
                  errmsg:
                    type: string
                    title: 返回信息
                  data:
                    type: object
                    properties:
                      uid:
                        type: string
                        title: 系统员工id
                      userId:
                        type: string
                        title: im员工id
                      name:
                        type: string
                        title: 名称
                      email:
                        type: string
                        title: 邮箱
                      avatar:
                        type: string
                        title: 头像
                      groups:
                        type: array
                        items:
                          type: object
                          properties:
                            groupName:
                              type: string
                              title: 小组名称
                            groupId:
                              type: string
                              title: 小组id
                          x-apifox-orders:
                            - groupName
                            - groupId
                          required:
                            - groupName
                            - groupId
                    x-apifox-orders:
                      - uid
                      - userId
                      - name
                      - email
                      - avatar
                      - groups
                    title: 员工信息
                    required:
                      - uid
                      - avatar
                      - email
                      - name
                      - userId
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
                errmsg: ''
                data:
                  uid: 646d8374c*****c7e00a62c
                  userId: test_userid
                  wecomUserId: test_userid
                  name: test
                  email: test@163.com
                  avatar: >-
                    https://wework.qpic.cn/bizmail/RIfbQWVt2B0IexZFGWO6I5kAku11ctWpia1rp0vnMzoias6bExUXOeSg/100
                  groups:
                    - groupName: test_group1
                      groupId: 646d818bafxxxxx5124fac59
                    - groupName: test_group2
                      groupId: 64758f0211xxxxx9615998f1
          headers: {}
          x-apifox-name: 成功
      security: []
      x-apifox-folder: 接口文档/企业级接口/成员接口/成员信息
      x-apifox-status: released
      x-run-in-apifox: https://app.apifox.com/web/project/6677121/apis/api-315430837-run
components:
  schemas: {}
  securitySchemes: {}
servers: []
security: []

```
