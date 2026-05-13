# 获取chatId

## OpenAPI Specification

```yaml
openapi: 3.0.1
info:
  title: ''
  description: ''
  version: 1.0.0
paths:
  /api/v2/getChatId:
    get:
      summary: 获取chatId
      deprecated: false
      description: |-
        通过任意一组参数均可以转换对应的chatId

        botUserId + externalUserId/roomChatId
        imBotId + imContactId/imRoomId 
      tags:
        - 接口文档/企业级接口/会话消息接口/会话接口
      parameters:
        - name: token
          in: query
          description: 企业级token
          required: true
          example: d12195ec829f4********9e79f1c0bc7
          schema:
            type: string
        - name: botUserId
          in: query
          description: im企业员工ID，和imBotId二选一
          required: true
          example: zhangsan
          schema:
            type: string
        - name: externalUserId
          in: query
          description: im联系人ID
          required: false
          example: wmrRhyBgAAvwBucWbf*****YsUo6XzCQ
          schema:
            type: string
        - name: roomChatId
          in: query
          description: im群聊ID
          required: false
          example: wrrRhyBgAAm*******5ZYCY98VzQ
          schema:
            type: string
        - name: imBotId
          in: query
          description: 本系统托管账号ID，和botUserId二选一
          required: true
          example: 16888****6578438
          schema:
            type: string
        - name: imContactId
          in: query
          description: 本系统内联系人ID
          required: false
          example: 7881****49347451
          schema:
            type: string
        - name: imRoomId
          in: query
          description: 本系统内群聊ID
          required: false
          example: R:10879****36728483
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
                    title: 返回信息
                  chatId:
                    type: string
                    title: chatid
                required:
                  - errcode
                  - errmsg
                  - chatId
                x-apifox-orders:
                  - errcode
                  - errmsg
                  - chatId
              example:
                errcode: 0
                errmsg: ok
                chatId: 681046253*****3b2fe4f1b
          headers: {}
          x-apifox-name: 成功
      security: []
      x-apifox-folder: 接口文档/企业级接口/会话消息接口/会话接口
      x-apifox-status: released
      x-run-in-apifox: https://app.apifox.com/web/project/6677121/apis/api-315430965-run
components:
  schemas: {}
  securitySchemes: {}
servers: []
security: []

```
