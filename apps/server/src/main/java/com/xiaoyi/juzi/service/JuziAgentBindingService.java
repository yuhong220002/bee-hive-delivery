package com.xiaoyi.juzi.service;

import com.xiaoyi.aimodel.service.AiAgentService;
import com.xiaoyi.aimodel.service.AiModelService;
import com.xiaoyi.aimodel.service.AiProviderService;
import com.xiaoyi.common.tenant.TenantContextAccessor;
import com.xiaoyi.juzi.entity.JuziAgentBinding;
import com.xiaoyi.juzi.entity.JuziAgentBindingStatus;
import com.xiaoyi.juzi.repository.JuziAgentBindingRepository;
import jakarta.inject.Singleton;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.util.List;
import java.util.Optional;

@Slf4j
@Singleton
@RequiredArgsConstructor
public class JuziAgentBindingService {
    private final JuziAgentBindingRepository bindingRepository;
    private final AiAgentService agentService;
    private final AiProviderService providerService;
    private final AiModelService modelService;
    private final TenantContextAccessor tenantContextAccessor;

    public Optional<JuziAgentBinding> findEnabledByBindingId(String bindingId) {
        if (bindingId == null || bindingId.isBlank()) {
            return Optional.empty();
        }
        return bindingRepository.findByBindingIdAndStatus(
            bindingId,
            JuziAgentBindingStatus.ENABLED
        );
    }

    public Optional<JuziAgentBinding> findByBindingId(String bindingId) {
        if (bindingId == null || bindingId.isBlank()) {
            return Optional.empty();
        }
        return bindingRepository.findByBindingId(bindingId);
    }

    public List<JuziAgentBinding> findAllByCurrentTenant() {
        String tenantId = tenantContextAccessor.getRequiredTenantId();
        return bindingRepository.findByTenantIdOrderByUpdatedTimeDesc(tenantId);
    }

    @Transactional
    public JuziAgentBinding createOrUpdate(CreateOrUpdateCommand command) {
        agentService.getById(command.agentId());
        providerService.getSystemProvider(command.providerCode());
        modelService.getSystemModel(command.providerCode(), command.modelCode());

        Optional<JuziAgentBinding> existing = bindingRepository.findByBindingId(command.bindingId());

        JuziAgentBinding binding = existing.orElseGet(JuziAgentBinding::new);
        binding.setBindingId(command.bindingId());
        binding.setAgentId(command.agentId());
        binding.setProviderCode(command.providerCode());
        binding.setModelCode(command.modelCode());
        binding.setStatus(command.status() != null ? command.status() : JuziAgentBindingStatus.ENABLED);
        binding.setDescription(command.description());

        if (existing.isPresent()) {
            log.info(
                "juzi agent binding updated bindingId={} agentId={} providerCode={} modelCode={} status={}",
                command.bindingId(),
                command.agentId(),
                command.providerCode(),
                command.modelCode(),
                binding.getStatus()
            );
            return bindingRepository.update(binding);
        }

        log.info(
            "juzi agent binding created bindingId={} agentId={} providerCode={} modelCode={} status={}",
            command.bindingId(),
            command.agentId(),
            command.providerCode(),
            command.modelCode(),
            binding.getStatus()
        );
        return bindingRepository.save(binding);
    }

    @Transactional
    public void delete(String bindingId) {
        if (bindingId == null || bindingId.isBlank()) {
            return;
        }
        bindingRepository.deleteByBindingId(bindingId);
        log.info("juzi agent binding deleted bindingId={}", bindingId);
    }

    @Transactional
    public Optional<JuziAgentBinding> updateStatus(String bindingId, JuziAgentBindingStatus status) {
        Optional<JuziAgentBinding> existing = bindingRepository.findByBindingId(bindingId);
        if (existing.isEmpty()) {
            return Optional.empty();
        }

        JuziAgentBinding binding = existing.get();
        binding.setStatus(status);
        JuziAgentBinding updated = bindingRepository.update(binding);
        log.info(
            "juzi agent binding status updated bindingId={} status={}",
            bindingId,
            status
        );
        return Optional.of(updated);
    }

    public record CreateOrUpdateCommand(
        String bindingId,
        String agentId,
        String providerCode,
        String modelCode,
        JuziAgentBindingStatus status,
        String description
    ) {
        public static CreateOrUpdateCommand of(
            String bindingId,
            String agentId,
            String providerCode,
            String modelCode
        ) {
            return new CreateOrUpdateCommand(
                bindingId,
                agentId,
                providerCode,
                modelCode,
                JuziAgentBindingStatus.ENABLED,
                null
            );
        }
    }
}
