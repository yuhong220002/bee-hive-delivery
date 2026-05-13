package com.xiaoyi.industryknowledge.entity;

import com.xiaoyi.common.model.BaseModel;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Entity(name = "IndustryKnowledge")
@Table(
    name = "xy_industry_knowledge",
    indexes = {
        @Index(name = "idx_xy_industry_knowledge_tenant_updated_time", columnList = "tenant_id,updated_time")
    }
)
@Getter
@Setter
public class IndustryKnowledge extends BaseModel {

    @Column(name = "question", nullable = false, length = 500)
    private String question;

    @Column(name = "answer", nullable = false, columnDefinition = "TEXT")
    private String answer;
}
