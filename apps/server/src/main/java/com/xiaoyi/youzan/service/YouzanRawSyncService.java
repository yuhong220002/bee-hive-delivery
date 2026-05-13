package com.xiaoyi.youzan.service;

import com.xiaoyi.common.tenant.TenantContextAccessor;
import com.xiaoyi.integration.staging.dto.RawSyncResponse;
import com.xiaoyi.integration.staging.dto.YouzanExternalUseridSyncResponse;
import com.xiaoyi.integration.staging.entity.RawYouzanCustomer;
import com.xiaoyi.integration.staging.entity.RawYouzanOrder;
import com.xiaoyi.integration.staging.entity.RawYouzanTag;
import com.xiaoyi.integration.staging.enums.ExternalUseridStatus;
import com.xiaoyi.integration.staging.enums.RawSyncStatus;
import com.xiaoyi.integration.staging.repository.RawYouzanCustomerRepository;
import com.xiaoyi.integration.staging.repository.RawYouzanOrderRepository;
import com.xiaoyi.integration.staging.repository.RawYouzanTagRepository;
import com.xiaoyi.youzan.entity.YouzanCredential;
import com.xiaoyi.youzan.repository.YouzanCredentialRepository;
import jakarta.inject.Singleton;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Singleton
public class YouzanRawSyncService {
    private final YouzanCredentialRepository credentialRepository;
    private final RawYouzanCustomerRepository rawYouzanCustomerRepository;
    private final RawYouzanTagRepository rawYouzanTagRepository;
    private final RawYouzanOrderRepository rawYouzanOrderRepository;
    private final YouzanManualSyncGateway gateway;
    private final TenantContextAccessor tenantContextAccessor;

    public YouzanRawSyncService(
        YouzanCredentialRepository credentialRepository,
        RawYouzanCustomerRepository rawYouzanCustomerRepository,
        RawYouzanTagRepository rawYouzanTagRepository,
        RawYouzanOrderRepository rawYouzanOrderRepository,
        YouzanManualSyncGateway gateway,
        TenantContextAccessor tenantContextAccessor
    ) {
        this.credentialRepository = credentialRepository;
        this.rawYouzanCustomerRepository = rawYouzanCustomerRepository;
        this.rawYouzanTagRepository = rawYouzanTagRepository;
        this.rawYouzanOrderRepository = rawYouzanOrderRepository;
        this.gateway = gateway;
        this.tenantContextAccessor = tenantContextAccessor;
    }

    public RawSyncResponse syncCustomers(String configId) {
        YouzanCredential credential = requireCredential(configId);
        return syncCustomerPayloads(credential, gateway.fetchCustomers(credential));
    }

    public YouzanManualSyncGateway.CustomerPageResult probeCustomersByCreated(
        String configId,
        LocalDateTime startCreated,
        LocalDateTime endCreated,
        int pageSize
    ) {
        YouzanCredential credential = requireCredential(configId);
        return gateway.fetchCustomersByCreated(credential, startCreated, endCreated, 1, pageSize);
    }

    public RawSyncResponse syncCustomersByCreatedPage(
        String configId,
        LocalDateTime startCreated,
        LocalDateTime endCreated,
        int pageNo,
        int pageSize
    ) {
        YouzanCredential credential = requireCredential(configId);
        YouzanManualSyncGateway.CustomerPageResult pageResult = gateway.fetchCustomersByCreated(
            credential,
            startCreated,
            endCreated,
            pageNo,
            pageSize
        );
        Map<String, YouzanManualSyncGateway.CustomerPayload> detailPayloadMap = new LinkedHashMap<>();
        List<String> yzOpenIds = pageResult.customers().stream()
            .map(YouzanManualSyncGateway.CustomerPayload::yzOpenId)
            .filter(id -> id != null && !id.isBlank())
            .distinct()
            .toList();
        for (int i = 0; i < yzOpenIds.size(); i += 50) {
            Set<String> batch = yzOpenIds.stream().skip(i).limit(50).collect(Collectors.toCollection(java.util.LinkedHashSet::new));
            for (YouzanManualSyncGateway.CustomerPayload detailPayload : gateway.fetchCustomersByYzOpenIds(credential, batch)) {
                detailPayloadMap.put(detailPayload.yzOpenId(), detailPayload);
            }
        }
        int writtenCount = 0;
        int failedCount = 0;
        for (YouzanManualSyncGateway.CustomerPayload summaryPayload : pageResult.customers()) {
            try {
                YouzanManualSyncGateway.CustomerPayload detailPayload = detailPayloadMap.get(summaryPayload.yzOpenId());
                if (detailPayload == null) {
                    throw new IllegalStateException("customer detail missing for yzOpenId=" + summaryPayload.yzOpenId());
                }
                saveCustomerPayload(credential, detailPayload);
                writtenCount++;
            } catch (RuntimeException e) {
                failedCount++;
            }
        }
        return new RawSyncResponse(true, writtenCount, failedCount);
    }

    public YouzanExternalUseridSyncResponse syncExternalUserid(String configId, List<String> rawRecordIds) {
        YouzanCredential credential = requireCredential(configId);
        if (rawRecordIds == null || rawRecordIds.isEmpty()) {
            throw new IllegalArgumentException("rawRecordIds不能为空");
        }
        int successCount = 0;
        int failureCount = 0;
        for (RawYouzanCustomer customer : rawYouzanCustomerRepository.findByTenantIdAndIdIn(credential.getTenantId(), rawRecordIds)) {
            try {
                String externalUserid = gateway.fetchExternalUserid(credential, customer.getYzOpenId());
                customer.setExternalUserid(externalUserid);
                customer.setExternalUseridStatus(externalUserid == null ? ExternalUseridStatus.NOT_BINDING : ExternalUseridStatus.SUCCESS);
                customer.setErrorMessage(null);
                rawYouzanCustomerRepository.update(customer);
                successCount++;
            } catch (RuntimeException e) {
                customer.setExternalUseridStatus(ExternalUseridStatus.FAILED);
                customer.setErrorMessage(e.getMessage());
                rawYouzanCustomerRepository.update(customer);
                failureCount++;
            }
        }
        return new YouzanExternalUseridSyncResponse(true, successCount, failureCount);
    }

    public RawSyncResponse syncTags(String configId) {
        YouzanCredential credential = requireCredential(configId);
        int writtenCount = 0;
        int failedCount = 0;
        for (YouzanManualSyncGateway.TagPayload payload : gateway.fetchTags(credential)) {
            try {
                RawYouzanTag entity = rawYouzanTagRepository
                    .findByTenantIdAndSourceConfigIdAndTagTypeAndSourceTagId(credential.getTenantId(), credential.getId(), payload.tagType(), payload.sourceTagId())
                    .orElseGet(RawYouzanTag::new);
                entity.setSourceConfigId(credential.getId());
                entity.setTagType(payload.tagType());
                entity.setSourceTagId(payload.sourceTagId());
                entity.setGroupId(payload.groupId());
                entity.setPayloadJson(payload.payloadJson());
                entity.setSyncStatus(RawSyncStatus.SUCCESS);
                entity.setErrorMessage(null);
                if (entity.getId() == null) {
                    rawYouzanTagRepository.save(entity);
                } else {
                    rawYouzanTagRepository.update(entity);
                }
                writtenCount++;
            } catch (RuntimeException e) {
                failedCount++;
            }
        }
        return new RawSyncResponse(true, writtenCount, failedCount);
    }

    public RawSyncResponse syncOrders(String configId) {
        YouzanCredential credential = requireCredential(configId);
        return syncOrderPayloads(credential, gateway.fetchOrders(credential));
    }

    public YouzanManualSyncGateway.OrderPageResult probeOrdersByCreated(
        String configId,
        LocalDateTime startCreated,
        LocalDateTime endCreated,
        int pageSize
    ) {
        YouzanCredential credential = requireCredential(configId);
        return gateway.fetchOrdersByCreated(credential, startCreated, endCreated, 1, pageSize);
    }

    public RawSyncResponse syncOrdersByCreatedPage(
        String configId,
        LocalDateTime startCreated,
        LocalDateTime endCreated,
        int pageNo,
        int pageSize
    ) {
        YouzanCredential credential = requireCredential(configId);
        YouzanManualSyncGateway.OrderPageResult pageResult = gateway.fetchOrdersByCreated(
            credential,
            startCreated,
            endCreated,
            pageNo,
            pageSize
        );
        int writtenCount = 0;
        int failedCount = 0;
        for (YouzanManualSyncGateway.OrderPayload summaryPayload : pageResult.orders()) {
            try {
                YouzanManualSyncGateway.OrderPayload detailPayload = gateway.fetchOrderDetail(credential, summaryPayload.tid());
                saveOrderPayload(credential, detailPayload);
                writtenCount++;
            } catch (RuntimeException e) {
                failedCount++;
            }
        }
        return new RawSyncResponse(true, writtenCount, failedCount);
    }

    private YouzanCredential requireCredential(String configId) {
        String tenantId = tenantContextAccessor.getRequiredTenantId();
        if (configId == null || configId.isBlank()) {
            throw new IllegalArgumentException("configId不能为空");
        }
        return credentialRepository.findByIdAndTenantId(configId, tenantId)
            .orElseThrow(() -> new IllegalArgumentException("有赞配置不存在"));
    }

    private RawSyncResponse syncOrderPayloads(YouzanCredential credential, List<YouzanManualSyncGateway.OrderPayload> payloads) {
        int writtenCount = 0;
        int failedCount = 0;
        for (YouzanManualSyncGateway.OrderPayload payload : payloads) {
            try {
                saveOrderPayload(credential, payload);
                writtenCount++;
            } catch (RuntimeException e) {
                failedCount++;
            }
        }
        return new RawSyncResponse(true, writtenCount, failedCount);
    }

    private RawSyncResponse syncCustomerPayloads(YouzanCredential credential, List<YouzanManualSyncGateway.CustomerPayload> payloads) {
        int writtenCount = 0;
        int failedCount = 0;
        for (YouzanManualSyncGateway.CustomerPayload payload : payloads) {
            try {
                saveCustomerPayload(credential, payload);
                writtenCount++;
            } catch (RuntimeException e) {
                failedCount++;
            }
        }
        return new RawSyncResponse(true, writtenCount, failedCount);
    }

    private void saveCustomerPayload(YouzanCredential credential, YouzanManualSyncGateway.CustomerPayload payload) {
        RawYouzanCustomer entity = rawYouzanCustomerRepository
            .findByTenantIdAndSourceConfigIdAndYzOpenId(credential.getTenantId(), credential.getId(), payload.yzOpenId())
            .orElseGet(RawYouzanCustomer::new);
        entity.setSourceConfigId(credential.getId());
        entity.setYzOpenId(payload.yzOpenId());
        entity.setSourceUpdatedAt(payload.sourceUpdatedAt());
        entity.setPayloadJson(payload.payloadJson());
        entity.setSyncStatus(RawSyncStatus.SUCCESS);
        entity.setExternalUseridStatus(entity.getExternalUseridStatus() == null ? ExternalUseridStatus.PENDING : entity.getExternalUseridStatus());
        entity.setErrorMessage(null);
        if (entity.getId() == null) {
            rawYouzanCustomerRepository.save(entity);
        } else {
            rawYouzanCustomerRepository.update(entity);
        }
    }

    private void saveOrderPayload(YouzanCredential credential, YouzanManualSyncGateway.OrderPayload payload) {
        RawYouzanOrder entity = rawYouzanOrderRepository
            .findByTenantIdAndSourceConfigIdAndTid(credential.getTenantId(), credential.getId(), payload.tid())
            .orElseGet(RawYouzanOrder::new);
        entity.setSourceConfigId(credential.getId());
        entity.setTid(payload.tid());
        entity.setYzOpenId(payload.yzOpenId());
        entity.setSourceUpdatedAt(payload.sourceUpdatedAt());
        entity.setPayloadJson(payload.payloadJson());
        entity.setSyncStatus(RawSyncStatus.SUCCESS);
        entity.setErrorMessage(null);
        if (entity.getId() == null) {
            rawYouzanOrderRepository.save(entity);
        } else {
            rawYouzanOrderRepository.update(entity);
        }
    }
}
