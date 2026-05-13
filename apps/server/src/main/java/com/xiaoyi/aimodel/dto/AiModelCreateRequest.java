package com.xiaoyi.aimodel.dto;

import io.micronaut.serde.annotation.Serdeable;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

@Serdeable
public record AiModelCreateRequest(
    @NotBlank @Size(max = 128) String modelCode,
    @NotBlank @Size(max = 64) String providerCode,
    @NotBlank @Size(max = 128) String modelName,
    @NotBlank @Size(max = 64) String capability,
    @NotNull @Positive Integer contextWindow,
    @Positive Integer outputLimit,
    Boolean reasoning,
    Boolean toolCall,
    @DecimalMin("0") BigDecimal costInput,
    @DecimalMin("0") BigDecimal costOutput,
    @DecimalMin("0") @DecimalMax("2") Double temperatureDefault
) {
}
