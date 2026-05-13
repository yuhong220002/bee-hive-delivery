# 查询企业下所有AI用户属性

## OpenAPI Specification

```yaml
openapi: 3.0.1
info:
  title: ''
  description: ''
  version: 1.0.0
paths:
  /api/v2/aiCustomAttr/list:
    get:
      summary: 查询企业下所有AI用户属性
      deprecated: false
      description: 查询当前企业下全部 AI 用户属性组及其属性定义。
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
      responses:
        '200':
          description: ''
          content:
            application/json:
              schema:
                type: object
                properties:
                  data:
                    type: array
                    items:
                      type: object
                      properties:
                        id:
                          type: string
                          title: 属性组id
                        org_id:
                          type: string
                          title: 企业id
                        name:
                          type: string
                          title: 属性组名称
                        order:
                          type: integer
                          title: 排序值
                        created_by:
                          type: string
                          title: 创建人
                        created_at:
                          type: integer
                          title: 创建时间
                        attrs:
                          type: array
                          items:
                            type: object
                            properties:
                              id:
                                type: string
                                title: 属性id
                              ai_attr_group_id:
                                type: string
                                title: 属性组id
                              org_id:
                                type: string
                                title: 企业id
                              attr_name:
                                type: string
                                title: 属性名称
                              scope:
                                type: string
                                title: 作用域
                                enum:
                                  - org
                                  - group
                                x-apifox-enum:
                                  - value: org
                                    name: ''
                                    description: 企业级（org）
                                  - value: group
                                    name: ''
                                    description: 小组级（group），见 group_ids
                              group_ids:
                                type: array
                                items:
                                  type: string
                                description: 哪些小组拥有该属性的权限，没有该字段即为全部小组可见
                                title: 小组id
                              description:
                                type: string
                                title: 属性描述
                              attr_data_type:
                                type: integer
                                title: 属性类型
                                enum:
                                  - 1
                                  - 2
                                  - 3
                                  - 4
                                x-apifox-enum:
                                  - value: 1
                                    name: ''
                                    description: 字符串类型
                                  - value: 2
                                    name: ''
                                    description: 数字类型
                                  - value: 3
                                    name: ''
                                    description: 布尔类型
                                  - value: 4
                                    name: ''
                                    description: 时间类型
                              created_by:
                                type: string
                                title: 创建人
                              created_at:
                                type: integer
                                title: 创建时间
                            required:
                              - id
                              - ai_attr_group_id
                              - org_id
                              - attr_name
                              - scope
                              - description
                              - attr_data_type
                              - created_by
                              - created_at
                            x-apifox-orders:
                              - id
                              - ai_attr_group_id
                              - org_id
                              - attr_name
                              - scope
                              - group_ids
                              - description
                              - attr_data_type
                              - created_by
                              - created_at
                      required:
                        - id
                        - org_id
                        - name
                        - created_by
                        - created_at
                        - attrs
                      x-apifox-orders:
                        - id
                        - org_id
                        - name
                        - order
                        - created_by
                        - created_at
                        - attrs
                required:
                  - data
                x-apifox-orders:
                  - data
              example:
                data:
                  - id: 696a13ae13d122570056cf7d
                    org_id: 646d818baf71f175124fabde
                    name: 测试组组组
                    order: 0
                    created_by: 646d8374c899c15c7e00a62c
                    created_at: 1768559534211
                    attrs:
                      - id: 696a140013d122570056cf99
                        ai_attr_group_id: 696a13ae13d122570056cf7d
                        org_id: 646d818baf71f175124fabde
                        attr_name: 测试属性2111123
                        scope: org
                        group_ids:
                          - 64758f02111f3bf9615998f1
                          - 64ed967cec7ddae0efdabf10
                          - 6867465ba63d8e7391a76984
                        description: '123111123'
                        attr_data_type: 3
                        created_by: 646d8374c899c15c7e00a62c
                        created_at: 1768559616010
          headers: {}
          x-apifox-name: 成功
      security: []
      x-apifox-folder: 接口文档/企业级接口/用户属性接口
      x-apifox-status: released
      x-run-in-apifox: https://app.apifox.com/web/project/6677121/apis/api-406677952-run
components:
  schemas: {}
  securitySchemes: {}
servers: []
security: []

```
