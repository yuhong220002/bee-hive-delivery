package com.xiaoyi.wework.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.xiaoyi.common.tenant.TenantContextAccessor;
import com.xiaoyi.integration.staging.dto.RawSyncResponse;
import com.xiaoyi.integration.staging.entity.RawWeworkContact;
import com.xiaoyi.integration.staging.entity.RawWeworkTag;
import com.xiaoyi.integration.staging.enums.RawSyncStatus;
import com.xiaoyi.integration.staging.repository.RawWeworkContactRepository;
import com.xiaoyi.integration.staging.repository.RawWeworkTagRepository;
import com.xiaoyi.wework.config.WeworkProperties;
import com.xiaoyi.wework.entity.WeworkConfig;
import com.xiaoyi.wework.repository.WeworkConfigRepository;
import io.micronaut.scheduling.TaskExecutors;
import jakarta.inject.Singleton;
import jakarta.inject.Named;
import lombok.extern.slf4j.Slf4j;
import me.chanjar.weixin.cp.api.WxCpService;
import me.chanjar.weixin.cp.bean.external.contact.WxCpExternalContactInfo;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.atomic.AtomicInteger;

@Slf4j
@Singleton
public class WeworkRawSyncService {
    private final WeworkConfigRepository weworkConfigRepository;
    private final RawWeworkContactRepository rawWeworkContactRepository;
    private final RawWeworkTagRepository rawWeworkTagRepository;
    private final WeworkManualSyncGateway gateway;
    private final TenantContextAccessor tenantContextAccessor;
    private final TenantAwareWxCpServiceFactory wxCpServiceFactory;
    private final ObjectMapper objectMapper;
    private final WeworkProperties weworkProperties;
    private final ExecutorService blockingExecutor;

    public WeworkRawSyncService(
        WeworkConfigRepository weworkConfigRepository,
        RawWeworkContactRepository rawWeworkContactRepository,
        RawWeworkTagRepository rawWeworkTagRepository,
        WeworkManualSyncGateway gateway,
        TenantContextAccessor tenantContextAccessor,
        TenantAwareWxCpServiceFactory wxCpServiceFactory,
        ObjectMapper objectMapper,
        WeworkProperties weworkProperties,
        @Named(TaskExecutors.BLOCKING) ExecutorService blockingExecutor
    ) {
        this.weworkConfigRepository = weworkConfigRepository;
        this.rawWeworkContactRepository = rawWeworkContactRepository;
        this.rawWeworkTagRepository = rawWeworkTagRepository;
        this.gateway = gateway;
        this.tenantContextAccessor = tenantContextAccessor;
        this.wxCpServiceFactory = wxCpServiceFactory;
        this.objectMapper = objectMapper;
        this.weworkProperties = weworkProperties;
        this.blockingExecutor = blockingExecutor;
    }

    public RawSyncResponse syncContacts(String configId) {
        return syncContacts(configId, 0, null);
    }

    public RawSyncResponse syncContacts(String configId, int startIndex, Integer employeeLimit) {
        WeworkConfig config = requireConfig(configId);
        try {
            WxCpService service = wxCpServiceFactory.getWxCpService(config.getTenantId());
            List<String> userIds = listEmployeeUserIds(service);
            List<String> batchUserIds = sliceEmployeeUserIds(userIds, startIndex, employeeLimit);
            log.info(
                "wework raw sync stage=employee-list tenantId={} configId={} employeeCount={} batchStart={} batchSize={}",
                config.getTenantId(),
                config.getId(),
                userIds.size(),
                startIndex,
                batchUserIds.size()
            );

            Set<String> seenExternalUserIds = new LinkedHashSet<>();
            AtomicInteger writtenCount = new AtomicInteger();
            AtomicInteger failedCount = new AtomicInteger();
            processEmployeesAndSyncContacts(config, service, batchUserIds, seenExternalUserIds, writtenCount, failedCount);
            log.info(
                "wework raw sync stage=external-contact-list tenantId={} configId={} employeeCount={} batchSize={} externalUserCount={}",
                config.getTenantId(),
                config.getId(),
                userIds.size(),
                batchUserIds.size(),
                seenExternalUserIds.size()
            );
            return new RawSyncResponse(true, writtenCount.get(), failedCount.get());
        } catch (Exception e) {
            throw new IllegalStateException("企微联系人同步失败: " + e.getMessage(), e);
        }
    }

    public RawSyncResponse syncTags(String configId) {
        WeworkConfig config = requireConfig(configId);
        int writtenCount = 0;
        int failedCount = 0;
        for (WeworkManualSyncGateway.TagPayload payload : gateway.fetchTags(config)) {
            try {
                RawWeworkTag entity = rawWeworkTagRepository
                    .findByTenantIdAndSourceConfigIdAndTagTypeAndSourceTagId(config.getTenantId(), config.getId(), payload.tagType(), payload.sourceTagId())
                    .orElseGet(RawWeworkTag::new);
                entity.setSourceConfigId(config.getId());
                entity.setTagType(payload.tagType());
                entity.setSourceTagId(payload.sourceTagId());
                entity.setGroupId(payload.groupId());
                entity.setPayloadJson(payload.payloadJson());
                entity.setSyncStatus(RawSyncStatus.SUCCESS);
                entity.setErrorMessage(null);
                if (entity.getId() == null) {
                    rawWeworkTagRepository.save(entity);
                } else {
                    rawWeworkTagRepository.update(entity);
                }
                writtenCount++;
            } catch (RuntimeException e) {
                failedCount++;
            }
        }
        return new RawSyncResponse(true, writtenCount, failedCount);
    }

    public RawSyncResponse syncContact(String configId, String externalUserId) {
        WeworkConfig config = requireConfig(configId);
        if (externalUserId == null || externalUserId.isBlank()) {
            throw new IllegalArgumentException("externalUserId不能为空");
        }
        try {
            WxCpExternalContactInfo detail = wxCpServiceFactory.getWxCpService(config.getTenantId())
                .getExternalContactService()
                .getContactDetail(externalUserId, null);
            RawWeworkContact entity = rawWeworkContactRepository
                .findByTenantIdAndSourceConfigIdAndExternalUserid(config.getTenantId(), config.getId(), externalUserId)
                .orElseGet(RawWeworkContact::new);
            entity.setSourceConfigId(config.getId());
            entity.setExternalUserid(externalUserId);
            entity.setSourceUpdatedAt(LocalDateTime.now());
            entity.setPayloadJson(objectMapper.writeValueAsString(detail));
            entity.setSyncStatus(RawSyncStatus.SUCCESS);
            entity.setErrorMessage(null);
            if (entity.getId() == null) {
                rawWeworkContactRepository.save(entity);
            } else {
                rawWeworkContactRepository.update(entity);
            }
            return new RawSyncResponse(true, 1, 0);
        } catch (Exception e) {
            throw new IllegalStateException("企微单联系人同步失败: " + e.getMessage(), e);
        }
    }

    public DetailSyncResult syncContactDetails(String configId, List<String> externalUserIds, int detailParallelism) {
        WeworkConfig config = requireConfig(configId);
        List<String> deduplicatedExternalUserIds = new ArrayList<>(new LinkedHashSet<>(
            externalUserIds == null ? List.of() : externalUserIds.stream().filter(value -> value != null && !value.isBlank()).toList()
        ));
        if (deduplicatedExternalUserIds.isEmpty()) {
            return new DetailSyncResult(0, 0, 0, List.of());
        }

        int parallelism = detailParallelism < 1 ? 1 : detailParallelism;

        try {
            WxCpService service = wxCpServiceFactory.getWxCpService(config.getTenantId());
            List<DetailSyncItemResult> itemResults = Collections.synchronizedList(new ArrayList<>());
            for (List<String> batch : partition(deduplicatedExternalUserIds, parallelism)) {
                List<CompletableFuture<Void>> futures = new ArrayList<>();
                for (String externalUserId : batch) {
                    futures.add(CompletableFuture.runAsync(
                        () -> {
                            DetailSyncItemResult itemResult = tenantContextAccessor.withTenantId(
                                config.getTenantId(),
                                () -> syncContactDetailResult(config, service, externalUserId)
                            );
                            itemResults.add(itemResult);
                        },
                        blockingExecutor
                    ));
                }
                CompletableFuture.allOf(futures.toArray(CompletableFuture[]::new)).join();
            }

            long successCount = itemResults.stream().filter(DetailSyncItemResult::success).count();
            long failedCount = itemResults.size() - successCount;
            return new DetailSyncResult(itemResults.size(), successCount, failedCount, itemResults);
        } catch (Exception ex) {
            throw new IllegalStateException("企微详情拉取失败: " + ex.getMessage(), ex);
        }
    }

    public RawSyncResponse syncContactsByUserId(String configId, String userId) {
        WeworkConfig config = requireConfig(configId);
        if (userId == null || userId.isBlank()) {
            throw new IllegalArgumentException("userId不能为空");
        }
        try {
            WxCpService service = wxCpServiceFactory.getWxCpService(config.getTenantId());
            int writtenCount = 0;
            int failedCount = 0;
            for (String externalUserId : listExternalContactsWithCursor(service, userId)) {
                try {
                    WxCpExternalContactInfo detail = service.getExternalContactService().getContactDetail(externalUserId, null);
                    RawWeworkContact entity = rawWeworkContactRepository
                        .findByTenantIdAndSourceConfigIdAndExternalUserid(config.getTenantId(), config.getId(), externalUserId)
                        .orElseGet(RawWeworkContact::new);
                    entity.setSourceConfigId(config.getId());
                    entity.setExternalUserid(externalUserId);
                    entity.setSourceUpdatedAt(LocalDateTime.now());
                    entity.setPayloadJson(objectMapper.writeValueAsString(detail));
                    entity.setSyncStatus(RawSyncStatus.SUCCESS);
                    entity.setErrorMessage(null);
                    if (entity.getId() == null) {
                        rawWeworkContactRepository.save(entity);
                    } else {
                        rawWeworkContactRepository.update(entity);
                    }
                    writtenCount++;
                } catch (Exception inner) {
                    failedCount++;
                }
            }
            return new RawSyncResponse(true, writtenCount, failedCount);
        } catch (Exception e) {
            throw new IllegalStateException("企微员工联系人同步失败: " + e.getMessage(), e);
        }
    }

    private List<String> listExternalContactsWithCursor(WxCpService service, String userId) throws Exception {
        List<String> result = new ArrayList<>();
        String cursor = null;
        do {
            StringBuilder url = new StringBuilder(resolveBaseUrl()).append("/cgi-bin/externalcontact/list?userid=").append(userId).append("&limit=1000");
            if (cursor != null && !cursor.isBlank()) {
                url.append("&cursor=").append(cursor);
            }
            String responseBody = service.get(url.toString(), null);
            var root = objectMapper.readTree(responseBody);
            ArrayNode externalUserIds = (ArrayNode) root.path("external_userid");
            for (int i = 0; i < externalUserIds.size(); i++) {
                result.add(externalUserIds.get(i).asText());
            }
            cursor = root.path("next_cursor").asText(null);
        } while (cursor != null && !cursor.isBlank());
        return result;
    }

    private List<String> listEmployeeUserIds(WxCpService service) throws Exception {
        var users = service.getUserService().listByDepartment(1L, true, 0);
        List<String> result = new ArrayList<>();
        for (var user : users) {
            if (user.getUserId() != null && !user.getUserId().isBlank()) {
                result.add(user.getUserId());
            }
        }
        result.sort(Comparator.naturalOrder());
        return result;
    }

    private List<String> sliceEmployeeUserIds(List<String> userIds, int startIndex, Integer employeeLimit) {
        if (startIndex < 0) {
            throw new IllegalArgumentException("startIndex不能小于0");
        }
        if (employeeLimit != null && employeeLimit <= 0) {
            throw new IllegalArgumentException("employeeLimit必须大于0");
        }
        if (startIndex >= userIds.size()) {
            return List.of();
        }
        int endIndex = employeeLimit == null ? userIds.size() : Math.min(userIds.size(), startIndex + employeeLimit);
        return new ArrayList<>(userIds.subList(startIndex, endIndex));
    }

    private void processEmployeesAndSyncContacts(
        WeworkConfig config,
        WxCpService service,
        List<String> userIds,
        Set<String> seenExternalUserIds,
        AtomicInteger writtenCount,
        AtomicInteger failedCount
    ) {
        AtomicInteger processedEmployees = new AtomicInteger();
        for (String userId : userIds) {
            try {
                List<String> externalUserIds = listExternalContactsWithCursor(service, userId);
                List<String> newExternalUserIds = new ArrayList<>();
                for (String externalUserId : externalUserIds) {
                    if (seenExternalUserIds.add(externalUserId)) {
                        newExternalUserIds.add(externalUserId);
                    }
                }
                syncContactDetailsInBatches(config, service, userId, newExternalUserIds, writtenCount, failedCount);
                int current = processedEmployees.incrementAndGet();
                log.info(
                    "wework raw sync stage=employee-contacts userId={} employeeProgress={}/{} employeeExternalCount={} newExternalCount={} cumulativeExternalCount={} writtenCount={} failedCount={}",
                    userId,
                    current,
                    userIds.size(),
                    externalUserIds.size(),
                    newExternalUserIds.size(),
                    seenExternalUserIds.size(),
                    writtenCount.get(),
                    failedCount.get()
                );
            } catch (Exception e) {
                int current = processedEmployees.incrementAndGet();
                log.warn(
                    "wework raw sync stage=employee-contacts userId={} employeeProgress={}/{} error={}",
                    userId,
                        current,
                        userIds.size(),
                        e.getMessage()
                    );
            }
        }
    }

    private void syncContactDetailsInBatches(
        WeworkConfig config,
        WxCpService service,
        String userId,
        List<String> externalUserIds,
        AtomicInteger writtenCount,
        AtomicInteger failedCount
    ) {
        List<List<String>> batches = partition(externalUserIds, 100);
        for (int batchIndex = 0; batchIndex < batches.size(); batchIndex++) {
            List<String> batch = batches.get(batchIndex);
            List<CompletableFuture<Void>> futures = new ArrayList<>();
            for (String externalUserId : batch) {
                futures.add(CompletableFuture.runAsync(() -> syncContactDetail(config, service, externalUserId, writtenCount, failedCount), blockingExecutor));
            }
            CompletableFuture.allOf(futures.toArray(CompletableFuture[]::new)).join();
            log.info(
                "wework raw sync stage=contact-detail-batch userId={} batchProgress={}/{} batchSize={} writtenCount={} failedCount={}",
                userId,
                batchIndex + 1,
                batches.size(),
                batch.size(),
                writtenCount.get(),
                failedCount.get()
            );
        }
    }

    private void syncContactDetail(
        WeworkConfig config,
        WxCpService service,
        String externalUserId,
        AtomicInteger writtenCount,
        AtomicInteger failedCount
    ) {
        try {
            WxCpExternalContactInfo detail = service.getExternalContactService().getContactDetail(externalUserId, null);
            RawWeworkContact entity = rawWeworkContactRepository
                .findByTenantIdAndSourceConfigIdAndExternalUserid(config.getTenantId(), config.getId(), externalUserId)
                .orElseGet(RawWeworkContact::new);
            entity.setSourceConfigId(config.getId());
            entity.setExternalUserid(externalUserId);
            entity.setSourceUpdatedAt(LocalDateTime.now());
            entity.setPayloadJson(objectMapper.writeValueAsString(detail));
            entity.setSyncStatus(RawSyncStatus.SUCCESS);
            entity.setErrorMessage(null);
            if (entity.getId() == null) {
                rawWeworkContactRepository.save(entity);
            } else {
                rawWeworkContactRepository.update(entity);
            }
            writtenCount.incrementAndGet();
        } catch (Exception e) {
            failedCount.incrementAndGet();
            log.warn("wework raw sync stage=contact-detail externalUserId={} error={}", externalUserId, e.getMessage());
        }
    }

    private DetailSyncItemResult syncContactDetailResult(
        WeworkConfig config,
        WxCpService service,
        String externalUserId
    ) {
        try {
            WxCpExternalContactInfo detail = service.getExternalContactService().getContactDetail(externalUserId, null);
            RawWeworkContact entity = rawWeworkContactRepository
                .findByTenantIdAndSourceConfigIdAndExternalUserid(config.getTenantId(), config.getId(), externalUserId)
                .orElseGet(RawWeworkContact::new);
            entity.setSourceConfigId(config.getId());
            entity.setExternalUserid(externalUserId);
            entity.setSourceUpdatedAt(LocalDateTime.now());
            entity.setPayloadJson(objectMapper.writeValueAsString(detail));
            entity.setSyncStatus(RawSyncStatus.SUCCESS);
            entity.setErrorMessage(null);
            if (entity.getId() == null) {
                rawWeworkContactRepository.save(entity);
            } else {
                rawWeworkContactRepository.update(entity);
            }
            return new DetailSyncItemResult(externalUserId, true, null);
        } catch (Exception ex) {
            return new DetailSyncItemResult(externalUserId, false, ex.getMessage());
        }
    }

    private List<List<String>> partition(List<String> values, int size) {
        List<List<String>> result = new ArrayList<>();
        for (int i = 0; i < values.size(); i += size) {
            result.add(values.subList(i, Math.min(values.size(), i + size)));
        }
        return result;
    }

    private String resolveBaseUrl() {
        String baseUrl = weworkProperties.getBaseUrl();
        if (baseUrl == null || baseUrl.isBlank()) {
            return "https://qyapi.weixin.qq.com";
        }
        return baseUrl;
    }

    private WeworkConfig requireConfig(String configId) {
        String tenantId = tenantContextAccessor.getRequiredTenantId();
        if (configId == null || configId.isBlank()) {
            throw new IllegalArgumentException("configId不能为空");
        }
        return weworkConfigRepository.findByIdAndTenantId(configId, tenantId)
            .orElseThrow(() -> new IllegalArgumentException("企微配置不存在"));
    }

    public record DetailSyncResult(
        long processedCount,
        long successCount,
        long failedCount,
        List<DetailSyncItemResult> itemResults
    ) {
    }

    public record DetailSyncItemResult(
        String externalUserId,
        boolean success,
        String errorMessage
    ) {
    }
}
