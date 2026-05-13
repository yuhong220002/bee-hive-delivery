package com.xiaoyi.integration.fusion.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.xiaoyi.common.tenant.TenantContextAccessor;
import com.xiaoyi.customerorder.entity.CustomerOrder;
import com.xiaoyi.customerorder.service.CustomerOrderService;
import com.xiaoyi.integration.common.IntegrationJsonUtils;
import com.xiaoyi.integration.fusion.dto.OrderFusionResponse;
import com.xiaoyi.integration.fusion.entity.CustomerAssetSourceMapping;
import com.xiaoyi.integration.fusion.exception.FusionOperationException;
import com.xiaoyi.integration.fusion.repository.CustomerAssetSourceMappingRepository;
import com.xiaoyi.integration.staging.entity.RawYouzanOrder;
import com.xiaoyi.integration.staging.repository.RawYouzanOrderRepository;
import jakarta.inject.Singleton;

@Singleton
public class OrderFusionService {
    private final TenantContextAccessor tenantContextAccessor;
    private final RawYouzanOrderRepository rawYouzanOrderRepository;
    private final CustomerAssetSourceMappingRepository customerAssetSourceMappingRepository;
    private final CustomerOrderService customerOrderService;
    private final FusionErrorLogService fusionErrorLogService;
    private final IntegrationJsonUtils jsonUtils;

    public OrderFusionService(
        TenantContextAccessor tenantContextAccessor,
        RawYouzanOrderRepository rawYouzanOrderRepository,
        CustomerAssetSourceMappingRepository customerAssetSourceMappingRepository,
        CustomerOrderService customerOrderService,
        FusionErrorLogService fusionErrorLogService,
        IntegrationJsonUtils jsonUtils
    ) {
        this.tenantContextAccessor = tenantContextAccessor;
        this.rawYouzanOrderRepository = rawYouzanOrderRepository;
        this.customerAssetSourceMappingRepository = customerAssetSourceMappingRepository;
        this.customerOrderService = customerOrderService;
        this.fusionErrorLogService = fusionErrorLogService;
        this.jsonUtils = jsonUtils;
    }

    public OrderFusionResponse fuse(String rawRecordId) {
        String tenantId = tenantContextAccessor.getRequiredTenantId();
        RawYouzanOrder raw = rawYouzanOrderRepository.findByIdAndTenantId(rawRecordId, tenantId)
            .orElseThrow(() -> new FusionOperationException("FUSION_RAW_NOT_FOUND", 404, "指定RAW记录不存在"));
        CustomerAssetSourceMapping mapping = customerAssetSourceMappingRepository
            .findByTenantIdAndSourceTypeAndSourceConfigIdAndSourceUserId(tenantId, "youzan", raw.getSourceConfigId(), raw.getYzOpenId())
            .orElse(null);
        if (mapping == null) {
            String errorId = fusionErrorLogService.record("youzan", "order", rawRecordId, raw.getTid(), "USER_NOT_FOUND", "订单对应客户尚未融合").getId();
            throw new FusionOperationException("FUSION_ORDER_ASSET_MISSING", 409, errorId);
        }
        JsonNode root = jsonUtils.readTree(raw.getPayloadJson());
        CustomerOrder order = new CustomerOrder();
        order.setAssetId(mapping.getAssetId());
        order.setSourceType("youzan");
        order.setSourceConfigId(raw.getSourceConfigId());
        order.setSourceOrderId(raw.getTid());
        order.setOrderStatus(firstNonBlank(jsonUtils.text(root, "/status"), "UNKNOWN"));
        order.setTotalAmount(jsonUtils.decimal(root, "/payment"));
        order.setPayTime(firstNonNull(jsonUtils.dateTime(root, "/pay_time"), jsonUtils.dateTime(root, "/payTime")));
        order.setPayloadJson(raw.getPayloadJson());
        CustomerOrder saved = customerOrderService.upsert(order);
        return new OrderFusionResponse(true, saved.getId(), saved.getAssetId(), null);
    }

    private String firstNonBlank(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value;
    }

    private <T> T firstNonNull(T value, T fallback) {
        return value == null ? fallback : value;
    }
}
