# 修改企业级API设置

## OpenAPI Specification

```yaml
openapi: 3.0.1
info:
  title: ''
  description: ''
  version: 1.0.0
paths:
  /api/v1/enterprise/apiConfig/update:
    post:
      summary: 修改企业级API设置
      deprecated: false
      description: |-
        本接口用于更新企业级API配置，支持企业级API的开关和URL地址配置
        所有请求参数字段均为可选，只传入需要更新的字段即可
      tags:
        - 接口文档/企业级接口/企业级API配置接口
      parameters:
        - name: token
          in: query
          description: 企业级token
          required: false
          example: 66fe7b0b027b4277bdadfb3236c230e5
          schema:
            type: string
        - name: Content-Type
          in: header
          description: ''
          required: false
          example: application/json
          schema:
            type: string
      requestBody:
        content:
          application/json:
            schema:
              type: object
              properties:
                enable:
                  type: boolean
                  title: 企业级API总开关
                addExternalContactUrl:
                  type: string
                  title: 新增客户回调URL
                enableAddExternalContact:
                  type: boolean
                  title: 是否启用新增客户回调
                rpaAddExternalContactUrl:
                  type: string
                  title: 新增客户回调-RPA URL
                enableRpaAddExternalContact:
                  type: boolean
                  title: 是否启用新增客户回调-RPA
                editExternalContactUrl:
                  type: string
                  title: 客户信息变更回调URL
                enableEditExternalContact:
                  type: boolean
                  title: 是否启用客户信息变更回调
                delExternalContactUrl:
                  type: string
                  title: 客户删除流失回调URL
                enableDelExternalContact:
                  type: boolean
                  title: 是否启用客户删除流失回调
                addExternalContactWithChatUrl:
                  type: string
                  title: 客户ID打通回调URL
                enableAddExternalContactWithChat:
                  type: boolean
                  title: 是否启用客户ID打通回调
                receiveMessageUrl:
                  type: string
                  title: 聊天消息回调URL
                enableReceiveMessage:
                  type: boolean
                  title: 是否启用聊天消息回调
                apiMessageCallbackUrl:
                  type: string
                  title: API发送消息结果回调URL
                enableApiMessageCallback:
                  type: boolean
                  title: 是否启用API发送消息结果回调
                apiAddBotCallbackUrl:
                  type: string
                  title: 账号托管事件回调URL
                enableApiAddBotCallbackUrl:
                  type: boolean
                  title: 是否启用账号托管事件回调
                apiBroadcastCallbackUrl:
                  type: string
                  title: 极速群发回调URL
                enableApiBroadcastCallbackUrl:
                  type: boolean
                  title: 是否启用极速群发回调
                apiDynamicCallbackUrl:
                  type: string
                  title: 动态素材获取回调URL
                enableApiDynamicCallbackUrl:
                  type: boolean
                  title: 是否启用动态素材获取回调
                apiMomentCallbackUrl:
                  type: string
                  title: 创建朋友圈回调URL
                enableApiMomentCallbackUrl:
                  type: boolean
                  title: 是否启用创建朋友圈回调
                apiMomentCommentCallbackUrl:
                  type: string
                  title: 朋友圈评论回调URL
                enableApiMomentCommentCallbackUrl:
                  type: boolean
                  title: 是否启用朋友圈评论回调
                apiMomentLikeCallbackUrl:
                  type: string
                  title: 朋友圈点赞回调URL
                enableApiMomentLikeCallbackUrl:
                  type: boolean
                  title: 是否启用朋友圈点赞回调
                apiCommonBroadcastCallbackUrl:
                  type: string
                  title: 企业级群发回调URL
                enableApiCommonBroadcastCallbackUrl:
                  type: boolean
                  title: 是否启用企业级群发回调
                apiBotNicknameCallbackUrl:
                  type: string
                  title: 托管账号昵称变更回调URL
                enableApiBotNicknameCallback:
                  type: boolean
                  title: 是否启用托管账号昵称变更回调
                apiBotRestrictedCallbackUrl:
                  type: string
                  title: 托管账号被限制回调URL
                enableApiBotRestrictedCallback:
                  type: boolean
                  title: 是否启用托管账号被限制回调
                apiMessageQueueCallbackUrl:
                  type: string
                  title: 队列发消息结果回调URL
                enableApiMessageQueueCallback:
                  type: boolean
                  title: 是否启用队列发消息结果回调
                apiFriendRequestCallbackUrl:
                  type: string
                  title: 好友申请回调URL
                enableApiFriendRequestCallback:
                  type: boolean
                  title: 是否启用好友申请回调
                apiMessageFrequentCallbackUrl:
                  type: string
                  title: 账号消息限制回调URL
                enableApiMessageFrequentCallback:
                  type: boolean
                  title: 是否启用账号消息限制回调
                unifiedContactChangeCallback:
                  type: string
                  title: 好友变更回调URL
                enableUnifiedContactChangeCallback:
                  type: boolean
                  title: 是否启用好友变更回调
              x-apifox-orders:
                - enable
                - addExternalContactUrl
                - enableAddExternalContact
                - rpaAddExternalContactUrl
                - enableRpaAddExternalContact
                - editExternalContactUrl
                - enableEditExternalContact
                - delExternalContactUrl
                - enableDelExternalContact
                - addExternalContactWithChatUrl
                - enableAddExternalContactWithChat
                - receiveMessageUrl
                - enableReceiveMessage
                - apiMessageCallbackUrl
                - enableApiMessageCallback
                - apiAddBotCallbackUrl
                - enableApiAddBotCallbackUrl
                - apiBroadcastCallbackUrl
                - enableApiBroadcastCallbackUrl
                - apiDynamicCallbackUrl
                - enableApiDynamicCallbackUrl
                - apiMomentCallbackUrl
                - enableApiMomentCallbackUrl
                - apiMomentCommentCallbackUrl
                - enableApiMomentCommentCallbackUrl
                - apiMomentLikeCallbackUrl
                - enableApiMomentLikeCallbackUrl
                - apiCommonBroadcastCallbackUrl
                - enableApiCommonBroadcastCallbackUrl
                - apiBotNicknameCallbackUrl
                - enableApiBotNicknameCallback
                - apiBotRestrictedCallbackUrl
                - enableApiBotRestrictedCallback
                - apiMessageQueueCallbackUrl
                - enableApiMessageQueueCallback
                - apiFriendRequestCallbackUrl
                - enableApiFriendRequestCallback
                - apiMessageFrequentCallbackUrl
                - enableApiMessageFrequentCallback
                - unifiedContactChangeCallback
                - enableUnifiedContactChangeCallback
            example:
              enable: true
              addExternalContactUrl: https://example.com/callback/add-contact
              enableAddExternalContact: true
              receiveMessageUrl: https://example.com/callback/receive-message
              enableReceiveMessage: true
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
                  errmsg:
                    type: string
                  data:
                    type: object
                    properties:
                      id:
                        type: string
                      orgId:
                        type: string
                      enable:
                        type: boolean
                      addExternalContactUrl:
                        type: string
                      enableAddExternalContact:
                        type: boolean
                      editExternalContactUrl:
                        type: string
                      enableEditExternalContact:
                        type: boolean
                      delExternalContactUrl:
                        type: string
                      enableDelExternalContact:
                        type: boolean
                      addExternalContactWithChatUrl:
                        type: string
                      enableAddExternalContactWithChat:
                        type: boolean
                      receiveMessageUrl:
                        type: string
                      enableReceiveMessage:
                        type: boolean
                      apiMessageCallbackUrl:
                        type: string
                      enableApiMessageCallback:
                        type: boolean
                      apiAddBotCallbackUrl:
                        type: string
                      enableApiAddBotCallbackUrl:
                        type: boolean
                      apiBroadcastCallbackUrl:
                        type: string
                      enableApiBroadcastCallbackUrl:
                        type: boolean
                      apiDynamicCallbackUrl:
                        type: string
                      enableApiDynamicCallbackUrl:
                        type: boolean
                      apiMomentCallbackUrl:
                        type: string
                      enableApiMomentCallbackUrl:
                        type: boolean
                      apiMomentCommentCallbackUrl:
                        type: string
                      enableApiMomentCommentCallbackUrl:
                        type: boolean
                      apiMomentLikeCallbackUrl:
                        type: string
                      enableApiMomentLikeCallbackUrl:
                        type: boolean
                      rpaAddExternalContactUrl:
                        type: string
                      enableRpaAddExternalContact:
                        type: boolean
                      apiCommonBroadcastCallbackUrl:
                        type: string
                      enableApiCommonBroadcastCallbackUrl:
                        type: boolean
                      apiBotNicknameCallbackUrl:
                        type: string
                      enableApiBotNicknameCallback:
                        type: boolean
                      apiBotRestrictedCallbackUrl:
                        type: string
                      enableApiBotRestrictedCallback:
                        type: boolean
                      apiMessageQueueCallbackUrl:
                        type: string
                      enableApiMessageQueueCallback:
                        type: boolean
                      apiFriendRequestCallbackUrl:
                        type: string
                      enableApiFriendRequestCallback:
                        type: boolean
                      apiMessageFrequentCallbackUrl:
                        type: string
                      enableApiMessageFrequentCallback:
                        type: boolean
                      unifiedContactChangeCallback:
                        type: string
                      enableUnifiedContactChangeCallback:
                        type: boolean
                    required:
                      - id
                      - orgId
                      - enable
                      - addExternalContactUrl
                      - enableAddExternalContact
                      - editExternalContactUrl
                      - enableEditExternalContact
                      - delExternalContactUrl
                      - enableDelExternalContact
                      - addExternalContactWithChatUrl
                      - enableAddExternalContactWithChat
                      - receiveMessageUrl
                      - enableReceiveMessage
                      - apiMessageCallbackUrl
                      - enableApiMessageCallback
                      - apiAddBotCallbackUrl
                      - enableApiAddBotCallbackUrl
                      - apiBroadcastCallbackUrl
                      - enableApiBroadcastCallbackUrl
                      - apiDynamicCallbackUrl
                      - enableApiDynamicCallbackUrl
                      - apiMomentCallbackUrl
                      - enableApiMomentCallbackUrl
                      - apiMomentCommentCallbackUrl
                      - enableApiMomentCommentCallbackUrl
                      - apiMomentLikeCallbackUrl
                      - enableApiMomentLikeCallbackUrl
                      - rpaAddExternalContactUrl
                      - enableRpaAddExternalContact
                      - apiCommonBroadcastCallbackUrl
                      - enableApiCommonBroadcastCallbackUrl
                      - apiBotNicknameCallbackUrl
                      - enableApiBotNicknameCallback
                      - apiBotRestrictedCallbackUrl
                      - enableApiBotRestrictedCallback
                      - apiMessageQueueCallbackUrl
                      - enableApiMessageQueueCallback
                      - apiFriendRequestCallbackUrl
                      - enableApiFriendRequestCallback
                      - apiMessageFrequentCallbackUrl
                      - enableApiMessageFrequentCallback
                      - unifiedContactChangeCallback
                      - enableUnifiedContactChangeCallback
                    x-apifox-orders:
                      - id
                      - orgId
                      - enable
                      - addExternalContactUrl
                      - enableAddExternalContact
                      - editExternalContactUrl
                      - enableEditExternalContact
                      - delExternalContactUrl
                      - enableDelExternalContact
                      - addExternalContactWithChatUrl
                      - enableAddExternalContactWithChat
                      - receiveMessageUrl
                      - enableReceiveMessage
                      - apiMessageCallbackUrl
                      - enableApiMessageCallback
                      - apiAddBotCallbackUrl
                      - enableApiAddBotCallbackUrl
                      - apiBroadcastCallbackUrl
                      - enableApiBroadcastCallbackUrl
                      - apiDynamicCallbackUrl
                      - enableApiDynamicCallbackUrl
                      - apiMomentCallbackUrl
                      - enableApiMomentCallbackUrl
                      - apiMomentCommentCallbackUrl
                      - enableApiMomentCommentCallbackUrl
                      - apiMomentLikeCallbackUrl
                      - enableApiMomentLikeCallbackUrl
                      - rpaAddExternalContactUrl
                      - enableRpaAddExternalContact
                      - apiCommonBroadcastCallbackUrl
                      - enableApiCommonBroadcastCallbackUrl
                      - apiBotNicknameCallbackUrl
                      - enableApiBotNicknameCallback
                      - apiBotRestrictedCallbackUrl
                      - enableApiBotRestrictedCallback
                      - apiMessageQueueCallbackUrl
                      - enableApiMessageQueueCallback
                      - apiFriendRequestCallbackUrl
                      - enableApiFriendRequestCallback
                      - apiMessageFrequentCallbackUrl
                      - enableApiMessageFrequentCallback
                      - unifiedContactChangeCallback
                      - enableUnifiedContactChangeCallback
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
                errmsg: ok
                data:
                  id: 646d8402854782bd566a6ab5
                  orgId: 646d818baf71f175124fabde
                  enable: true
                  addExternalContactUrl: >-
                    https://auto-test-stage.shuzhainew.com/api/wecom_api_new_contact
                  enableAddExternalContact: true
                  editExternalContactUrl: >-
                    https://auto-test-stage.shuzhainew.com/api/wecom_contact_change
                  enableEditExternalContact: true
                  delExternalContactUrl: https://auto-test-stage.shuzhainew.com/api/del_contact
                  enableDelExternalContact: true
                  addExternalContactWithChatUrl: https://auto-test-stage.shuzhainew.com/api/datong
                  enableAddExternalContactWithChat: true
                  receiveMessageUrl: https://auto-test-stage.shuzhainew.com/api/test_banned66666
                  enableReceiveMessage: true
                  apiMessageCallbackUrl: https://auto-test-stage.shuzhainew.com/api/testapi/message
                  enableApiMessageCallback: true
                  apiAddBotCallbackUrl: https://auto-test-stage.shuzhainew.com/api/new_bot
                  enableApiAddBotCallbackUrl: true
                  apiBroadcastCallbackUrl: >-
                    https://auto-test-stage.shuzhainew.com/api/v2/wecomMessage/result
                  enableApiBroadcastCallbackUrl: true
                  apiDynamicCallbackUrl: >-
                    https://auto-test-stage.shuzhainew.com/api/dynamic_materials_test
                  enableApiDynamicCallbackUrl: true
                  apiMomentCallbackUrl: >-
                    https://auto-test-stage.shuzhainew.com/api/test_api_moment_record
                  enableApiMomentCallbackUrl: true
                  apiMomentCommentCallbackUrl: https://auto-test-stage.shuzhainew.com/api/pinglun
                  enableApiMomentCommentCallbackUrl: true
                  apiMomentLikeCallbackUrl: >-
                    https://auto-test-stage.shuzhainew.com/api/test_api_create_like
                  enableApiMomentLikeCallbackUrl: true
                  rpaAddExternalContactUrl: >-
                    https://auto-test-stage.shuzhainew.com/api/test_api_new_contact
                  enableRpaAddExternalContact: true
                  apiCommonBroadcastCallbackUrl: https://auto-test-stage.shuzhainew.com/api/broadcast_record
                  enableApiCommonBroadcastCallbackUrl: true
                  apiBotNicknameCallbackUrl: https://auto-test-stage.shuzhainew.com/api/update_bot_name
                  enableApiBotNicknameCallback: true
                  apiBotRestrictedCallbackUrl: https://auto-test-stage.shuzhainew.com/api/error_bot
                  enableApiBotRestrictedCallback: true
                  apiMessageQueueCallbackUrl: https://auto-test-stage.shuzhainew.com/api/org_message_queue
                  enableApiMessageQueueCallback: true
                  apiFriendRequestCallbackUrl: https://auto-test-stage.shuzhainew.com/api/test/pass/contact
                  enableApiFriendRequestCallback: true
                  apiMessageFrequentCallbackUrl: https://auto-test-stage.shuzhainew.com/api/error_message
                  enableApiMessageFrequentCallback: true
                  unifiedContactChangeCallback: https://auto-test-stage.shuzhiainew.com/api/change_friend
                  enableUnifiedContactChangeCallback: true
          headers: {}
          x-apifox-name: 成功
      security: []
      x-apifox-folder: 接口文档/企业级接口/企业级API配置接口
      x-apifox-status: released
      x-run-in-apifox: https://app.apifox.com/web/project/6677121/apis/api-395075623-run
components:
  schemas: {}
  securitySchemes: {}
servers: []
security: []

```
