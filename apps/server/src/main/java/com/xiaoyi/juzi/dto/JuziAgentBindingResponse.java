package com.xiaoyi.juzi.dto;

import com.xiaoyi.juzi.entity.JuziAgentBinding;
import com.xiaoyi.juzi.entity.JuziAgentBindingStatus;
import io.micronaut.serde.annotation.Serdeable;

import java.time.LocalDateTime;

@Serdeable
public record JuziAgentBindingResponse(
    String id,
    String tenantId,
    String bindingId,
    String agentId,
    String agentName,
    String botNickName,
    String providerCode,
    String modelCode,
    JuziAgentBindingStatus status,
    String description,
    LocalDateTime createdTime,
    LocalDateTime updatedTime
) {
    public static JuziAgentBindingResponse from(JuziAgentBinding binding, String agentName, String botNickName) {
        return new JuziAgentBindingResponse(
            binding.getId(),
            binding.getTenantId(),
            binding.getBindingId(),
            binding.getAgentId(),
            agentName,
            botNickName,
            binding.getProviderCode(),
            binding.getModelCode(),
            binding.getStatus(),
            binding.getDescription(),
            binding.getCreatedTime(),
            binding.getUpdatedTime()
        );
    }
}
