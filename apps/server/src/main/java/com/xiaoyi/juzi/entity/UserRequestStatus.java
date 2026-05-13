package com.xiaoyi.juzi.entity;

import com.xiaoyi.common.model.BaseModel;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Entity(name = "xy_user_request_status")
@Table(
    name = "xy_user_request_status",
    indexes = {
        @Index(name = "idx_request_status_conversation_status", columnList = "tenant_id,conversation_id,status,created_time"),
        @Index(name = "idx_request_status_request_id", columnList = "request_id"),
        @Index(name = "idx_request_status_message_id", columnList = "tenant_id,message_id")
    }
)
@Getter
@Setter
public class UserRequestStatus extends BaseModel {
    @Column(name = "conversation_id", nullable = false, length = 128)
    private String conversationId;

    @Column(name = "user_id", nullable = false, length = 128)
    private String userId;

    @Column(name = "request_id", nullable = false, length = 128)
    private String requestId;

    @Column(name = "status", nullable = false, length = 32)
    private String status;

    @Column(name = "message_id", nullable = false, length = 128)
    private String messageId;

    public static final class Status {
        public static final String PROCESSING = "PROCESSING";
        public static final String COMPLETED = "COMPLETED";
        public static final String INTERRUPTED = "INTERRUPTED";
        public static final String TIMEOUT = "TIMEOUT";

        private Status() {
        }
    }
}
