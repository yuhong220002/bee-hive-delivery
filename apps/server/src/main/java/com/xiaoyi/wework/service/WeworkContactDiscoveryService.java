package com.xiaoyi.wework.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.xiaoyi.common.tenant.TenantContextAccessor;
import com.xiaoyi.wework.config.WeworkProperties;
import com.xiaoyi.wework.entity.WeworkConfig;
import com.xiaoyi.wework.repository.WeworkConfigRepository;
import jakarta.inject.Singleton;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.chanjar.weixin.common.error.WxErrorException;
import me.chanjar.weixin.cp.api.WxCpService;
import me.chanjar.weixin.cp.bean.WxCpUser;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Singleton
@RequiredArgsConstructor
@Slf4j
public class WeworkContactDiscoveryService {

    private static final int DEFAULT_OWNER_PAGE_SIZE = 1000;
    private static final int MAX_OWNER_PAGE_SIZE = 1000;
    private static final long ERR_NO_EXTERNAL_CONTACT_RELATION = 84061L;

    private final WeworkConfigRepository weworkConfigRepository;
    private final TenantContextAccessor tenantContextAccessor;
    private final TenantAwareWxCpServiceFactory wxCpServiceFactory;
    private final WeworkProperties weworkProperties;
    private final ObjectMapper objectMapper;

    public DiscoveryResult discover(String configId, boolean skipDisabledOwners, int employeePageSize) {
        WeworkConfig config = requireConfig(configId);
        try {
            WxCpService service = wxCpServiceFactory.getWxCpService(config.getTenantId());
            List<WxCpUser> owners = listOwners(service, skipDisabledOwners);
            Map<String, String> externalToOwner = new LinkedHashMap<>();
            int normalizedPageSize = normalizeEmployeePageSize(employeePageSize);

            for (WxCpUser owner : owners) {
                List<String> externalUserIds = listExternalContactsWithCursor(service, owner.getUserId(), normalizedPageSize);
                for (String externalUserId : externalUserIds) {
                    externalToOwner.putIfAbsent(externalUserId, owner.getUserId());
                }
            }

            List<DiscoveredExternalContact> contacts = externalToOwner.entrySet().stream()
                .map(entry -> new DiscoveredExternalContact(entry.getValue(), entry.getKey()))
                .toList();

            log.info(
                "wework discovery stage=done tenantId={} configId={} ownerCount={} deduplicatedExternalUserCount={}",
                config.getTenantId(),
                config.getId(),
                owners.size(),
                contacts.size()
            );

            return new DiscoveryResult(config.getTenantId(), config.getId(), owners.size(), contacts);
        } catch (Exception ex) {
            throw new IllegalStateException("企微联系人发现失败: " + ex.getMessage(), ex);
        }
    }

    private List<WxCpUser> listOwners(WxCpService service, boolean skipDisabledOwners) throws Exception {
        List<WxCpUser> users = service.getUserService().listByDepartment(1L, true, 0);
        List<WxCpUser> owners = new ArrayList<>();
        for (WxCpUser user : users) {
            if (user.getUserId() == null || user.getUserId().isBlank()) {
                continue;
            }
            if (skipDisabledOwners && user.getStatus() != null && user.getStatus() != 1) {
                continue;
            }
            owners.add(user);
        }
        owners.sort(Comparator.comparing(WxCpUser::getUserId));
        return owners;
    }

    private List<String> listExternalContactsWithCursor(WxCpService service, String ownerUserId, int pageSize) throws Exception {
        List<String> result = new ArrayList<>();
        String cursor = null;
        do {
            StringBuilder url = new StringBuilder(resolveBaseUrl())
                .append("/cgi-bin/externalcontact/list?userid=")
                .append(ownerUserId)
                .append("&limit=")
                .append(pageSize);
            if (cursor != null && !cursor.isBlank()) {
                url.append("&cursor=").append(cursor);
            }
            String responseBody;
            try {
                responseBody = service.get(url.toString(), null);
            } catch (WxErrorException ex) {
                if (ex.getError() != null && ex.getError().getErrorCode() == ERR_NO_EXTERNAL_CONTACT_RELATION) {
                    log.debug("wework discovery stage=skip-owner-no-external-contact ownerUserId={}", ownerUserId);
                    return List.of();
                }
                throw ex;
            }
            JsonNode root = objectMapper.readTree(responseBody);
            ArrayNode externalUserIds = (ArrayNode) root.path("external_userid");
            for (int i = 0; i < externalUserIds.size(); i++) {
                String externalUserId = externalUserIds.get(i).asText();
                if (externalUserId != null && !externalUserId.isBlank()) {
                    result.add(externalUserId);
                }
            }
            cursor = root.path("next_cursor").asText(null);
        } while (cursor != null && !cursor.isBlank());
        return result;
    }

    private int normalizeEmployeePageSize(int employeePageSize) {
        if (employeePageSize < 1) {
            return DEFAULT_OWNER_PAGE_SIZE;
        }
        return Math.min(employeePageSize, MAX_OWNER_PAGE_SIZE);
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

    public record DiscoveryResult(
        String tenantId,
        String configId,
        int ownerCount,
        List<DiscoveredExternalContact> contacts
    ) {
    }

    public record DiscoveredExternalContact(
        String ownerUserId,
        String externalUserId
    ) {
    }
}
