package com.xiaoyi.customerorder.service;

import com.xiaoyi.common.tenant.TenantContextAccessor;
import com.xiaoyi.customerorder.entity.CustomerOrder;
import com.xiaoyi.customerorder.repository.CustomerOrderRepository;
import jakarta.inject.Singleton;

import java.util.List;

@Singleton
public class CustomerOrderService {
    private final CustomerOrderRepository customerOrderRepository;
    private final TenantContextAccessor tenantContextAccessor;

    public CustomerOrderService(CustomerOrderRepository customerOrderRepository, TenantContextAccessor tenantContextAccessor) {
        this.customerOrderRepository = customerOrderRepository;
        this.tenantContextAccessor = tenantContextAccessor;
    }

    public CustomerOrder upsert(CustomerOrder order) {
        String tenantId = tenantContextAccessor.getRequiredTenantId();
        return customerOrderRepository.findByTenantIdAndSourceTypeAndSourceConfigIdAndSourceOrderId(
                tenantId,
                order.getSourceType(),
                order.getSourceConfigId(),
                order.getSourceOrderId())
            .map(existing -> {
                existing.setAssetId(order.getAssetId());
                existing.setOrderStatus(order.getOrderStatus());
                existing.setTotalAmount(order.getTotalAmount());
                existing.setPayTime(order.getPayTime());
                existing.setPayloadJson(order.getPayloadJson());
                return customerOrderRepository.update(existing);
            })
            .orElseGet(() -> customerOrderRepository.save(order));
    }

    public List<CustomerOrder> listByAssetId(String assetId) {
        return customerOrderRepository.findByTenantIdAndAssetId(tenantContextAccessor.getRequiredTenantId(), assetId);
    }
}
