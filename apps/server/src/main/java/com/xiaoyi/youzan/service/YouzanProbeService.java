package com.xiaoyi.youzan.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.xiaoyi.youzan.dto.YouzanProbeResultResponse;
import com.xiaoyi.youzan.dto.YouzanProbeSummaryResponse;
import jakarta.inject.Singleton;
import lombok.RequiredArgsConstructor;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Singleton
@RequiredArgsConstructor
public class YouzanProbeService {
    private static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final YouzanApiClient youzanApiClient;

    public YouzanProbeSummaryResponse probeAll(String tenantId) {
        return new YouzanProbeSummaryResponse(
            probeOrders(tenantId, null, null, 1, 20),
            probeCustomers(tenantId, "13800138000"),
            probeTags(tenantId, "test-yz-open-id")
        );
    }

    public YouzanProbeResultResponse probeOrders(
        String tenantId,
        String startCreated,
        String endCreated,
        Integer pageNo,
        Integer pageSize
    ) {
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("page_no", pageNo == null ? 1 : pageNo);
        params.put("page_size", pageSize == null ? 20 : pageSize);
        params.put("start_created", startCreated == null ? defaultStartCreated() : startCreated);
        params.put("end_created", endCreated == null ? defaultEndCreated() : endCreated);
        return executeProbe("orders", "youzan.trades.sold.get", "4.0.4", tenantId, params);
    }

    public YouzanProbeResultResponse probeCustomers(String tenantId, String phone) {
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("phones", toJsonArray(phone == null || phone.isBlank() ? "13800138000" : phone));
        return executeProbe("customers", "youzan.scrm.customer.list.phone", "1.0.0", tenantId, params);
    }

    public YouzanProbeResultResponse probeCustomerListByYzOpenIds(String tenantId, String yzOpenIdsJson) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("yz_open_ids", parseJsonArray(yzOpenIdsJson));
        body.put("is_do_ext_point", false);
        return executeJsonProbe("customer-list-yzopenid", "youzan.scrm.customer.list.yzopenid", "1.0.0", tenantId, body);
    }

    public YouzanProbeResultResponse probeCustomerList(String tenantId, Integer pageNo, Integer pageSize, String tagIds) {
        return probeCustomerList(tenantId, null, null, null, pageNo, pageSize, null, null, tagIds, null);
    }

    public YouzanProbeResultResponse probeCustomerList(
        String tenantId,
        Short isMember,
        Long createdAtStart,
        Long createdAtEnd,
        Integer pageNo,
        Integer pageSize,
        Long createdMemberAtStart,
        Long createdMemberAtEnd,
        String tagIds,
        Boolean hasMobile
    ) {
        Map<String, Object> params = new LinkedHashMap<>();
        if (isMember != null) {
            params.put("is_member", isMember);
        }
        if (createdAtStart != null) {
            params.put("created_at_start", createdAtStart);
        }
        if (createdAtEnd != null) {
            params.put("created_at_end", createdAtEnd);
        }
        params.put("page_no", pageNo == null ? 1 : pageNo);
        params.put("page_size", pageSize == null ? 20 : pageSize);
        if (createdMemberAtStart != null) {
            params.put("created_member_at_start", createdMemberAtStart);
        }
        if (createdMemberAtEnd != null) {
            params.put("created_member_at_end", createdMemberAtEnd);
        }
        if (tagIds != null && !tagIds.isBlank()) {
            params.put("tag_ids", tagIds);
        }
        if (hasMobile != null) {
            params.put("has_mobile", hasMobile);
        }
        return executeProbe("customer-list", "youzan.scrm.customer.list", "1.0.0", tenantId, params);
    }

    public YouzanProbeResultResponse probeExternalUserId(String tenantId, String yzOpenId) {
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("yz_open_id", yzOpenId == null || yzOpenId.isBlank() ? "2tkmWli51484329375938654208" : yzOpenId);
        return executeProbe("external-user-id", "youzan.users.customer.get.externalUserId", "1.0.0", tenantId, params);
    }

    public YouzanProbeResultResponse probeCustomerDetail(
        String tenantId,
        String accountId,
        Integer accountType,
        String fields
    ) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("fields", fields == null || fields.isBlank() ? "user_base,tags,benefit_cards" : fields);

        Map<String, Object> accountInfo = new LinkedHashMap<>();
        accountInfo.put("account_id", accountId == null || accountId.isBlank() ? "18366607767" : accountId);
        accountInfo.put("account_type", accountType == null ? 2 : accountType);
        body.put("account_info", accountInfo);

        return executeJsonProbe("customer-detail", "youzan.scrm.customer.detail.get", "1.0.1", tenantId, body);
    }

    public YouzanProbeResultResponse probeTags(String tenantId, String yzOpenId) {
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("account", toAccountJson(yzOpenId == null || yzOpenId.isBlank() ? "test-yz-open-id" : yzOpenId));
        return executeProbe("tags", "youzan.scrm.tagrelation.query", "1.0.0", tenantId, params);
    }

    public YouzanProbeResultResponse probeTagCategoryList(
        String tenantId,
        String tagCategoryName,
        Integer page,
        Integer pageSize
    ) {
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("tag_category_name", tagCategoryName == null ? "" : tagCategoryName);
        params.put("page", page == null ? 1 : page);
        params.put("page_size", pageSize == null ? 20 : pageSize);
        return executeProbe("tag-category-list", "youzan.scrm.tag.category.list", "1.0.1", tenantId, params);
    }

    public YouzanProbeResultResponse probeTagCategoryGet(String tenantId, Long tagCategoryId) {
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("tag_category_id", tagCategoryId == null ? 385954L : tagCategoryId);
        return executeProbe("tag-category-get", "youzan.scrm.tag.category.get", "1.0.0", tenantId, params);
    }

    private YouzanProbeResultResponse executeProbe(
        String category,
        String apiName,
        String version,
        String tenantId,
        Map<String, Object> params
    ) {
        try {
            JsonNode response = youzanApiClient.callFormApi(tenantId, apiName, version, params);
            return new YouzanProbeResultResponse(
                category,
                apiName,
                version,
                params,
                true,
                "ok",
                response.toPrettyString()
            );
        } catch (RuntimeException e) {
            return new YouzanProbeResultResponse(
                category,
                apiName,
                version,
                params,
                false,
                e.getMessage(),
                null
            );
        }
    }

    private YouzanProbeResultResponse executeJsonProbe(
        String category,
        String apiName,
        String version,
        String tenantId,
        Map<String, Object> body
    ) {
        try {
            JsonNode response = youzanApiClient.callJsonApi(tenantId, apiName, version, body);
            return new YouzanProbeResultResponse(
                category,
                apiName,
                version,
                body,
                true,
                "ok",
                response.toPrettyString()
            );
        } catch (RuntimeException e) {
            return new YouzanProbeResultResponse(
                category,
                apiName,
                version,
                body,
                false,
                e.getMessage(),
                null
            );
        }
    }

    private String defaultStartCreated() {
        return LocalDateTime.now().minusDays(30).format(DATE_TIME_FORMATTER);
    }

    private String defaultEndCreated() {
        return LocalDateTime.now().format(DATE_TIME_FORMATTER);
    }

    private String toJsonArray(String value) {
        return "[\"" + value + "\"]";
    }

    private List<String> parseJsonArray(String value) {
        try {
            JsonNode node = new com.fasterxml.jackson.databind.ObjectMapper().readTree(value);
            if (!node.isArray()) {
                throw new IllegalArgumentException("yzOpenIds must be a JSON array string");
            }
            List<String> result = new ArrayList<>();
            for (JsonNode item : node) {
                if (!item.asText().isBlank()) {
                    result.add(item.asText());
                }
            }
            return result;
        } catch (Exception e) {
            throw new IllegalArgumentException("yzOpenIds must be a JSON array string", e);
        }
    }

    private String toAccountJson(String yzOpenId) {
        return "{\"account_id\":\"" + yzOpenId + "\",\"account_type\":5}";
    }
}
