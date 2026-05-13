package com.xiaoyi.juzi.spi;

import com.xiaoyi.chat.entity.ChatMessage;
import com.xiaoyi.juzi.enums.JuziMessageType;

import java.util.List;

public interface JuziReplyGateway {
    ReplyResult generateReply(ReplyRequest request);

    record ReplyRequest(
        String tenantId,
        String conversationId,
        String requestId,
        String messageId,
        String userId,
        String externalUserId,
        String imBotId,
        String imContactId,
        String imRoomId,
        String juziToken,
        String content,
        JuziMessageType messageType,
        boolean groupChat,
        String imageUrl,
        String businessContext,
        String responseSchema
    ) {
    }

    record ReplyResult(Status status, List<String> replies, String message, ChatMessage chatMessage) {
        public static ReplyResult success(List<String> replies, ChatMessage chatMessage) {
            return new ReplyResult(Status.SUCCESS, replies, "success", chatMessage);
        }

        public static ReplyResult accepted(String message) {
            return new ReplyResult(Status.ACCEPTED, List.of(), message, null);
        }

        public static ReplyResult unsupported(String message) {
            return new ReplyResult(Status.UNSUPPORTED, List.of(), message, null);
        }

        public static ReplyResult failure(String message) {
            return new ReplyResult(Status.FAILURE, List.of(), message, null);
        }
    }

    enum Status {
        ACCEPTED,
        SUCCESS,
        UNSUPPORTED,
        FAILURE
    }
}
