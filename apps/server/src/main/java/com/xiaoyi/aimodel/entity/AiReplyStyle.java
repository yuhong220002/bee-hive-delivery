package com.xiaoyi.aimodel.entity;

import com.xiaoyi.aimodel.enums.AiConfigCategory;
import com.xiaoyi.aimodel.enums.AiConfigStatus;
import com.xiaoyi.common.model.BaseModel;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(
    name = "xy_ai_reply_style",
    uniqueConstraints = {
        @UniqueConstraint(
            name = "uniq_ai_reply_style_tenant_code",
            columnNames = {"tenant_id", "style_code"}
        )
    },
    indexes = {
        @Index(name = "idx_ai_reply_style_status", columnList = "status")
    }
)
@Getter
@Setter
public class AiReplyStyle extends BaseModel {

    @Column(name = "style_code", nullable = false, length = 64)
    private String styleCode;

    @Column(name = "style_name", nullable = false, length = 128)
    private String styleName;

    @Column(name = "style_prompt", nullable = false, columnDefinition = "text")
    private String stylePrompt;

    @Enumerated(EnumType.STRING)
    @Column(name = "category", length = 32)
    private AiConfigCategory category;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 16)
    private AiConfigStatus status = AiConfigStatus.ENABLED;

    @Column(name = "description", length = 512)
    private String description;
}
