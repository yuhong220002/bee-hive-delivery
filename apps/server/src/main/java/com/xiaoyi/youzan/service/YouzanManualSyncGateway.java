package com.xiaoyi.youzan.service;

import com.xiaoyi.youzan.entity.YouzanCredential;

import java.time.LocalDateTime;
import java.util.List;

public interface YouzanManualSyncGateway {
    List<CustomerPayload> fetchCustomers(YouzanCredential credential);
    CustomerPageResult fetchCustomersByCreated(YouzanCredential credential, LocalDateTime startCreated, LocalDateTime endCreated, int pageNo, int pageSize);
    String fetchExternalUserid(YouzanCredential credential, String yzOpenId);
    List<TagPayload> fetchTags(YouzanCredential credential);
    List<OrderPayload> fetchOrders(YouzanCredential credential);
    OrderPageResult fetchOrdersByCreated(YouzanCredential credential, LocalDateTime startCreated, LocalDateTime endCreated, int pageNo, int pageSize);
    OrderPayload fetchOrderDetail(YouzanCredential credential, String tid);

    List<CustomerPayload> fetchCustomersByYzOpenIds(YouzanCredential credential, java.util.Set<String> yzOpenIds);

    record CustomerPayload(String yzOpenId, String mobile, LocalDateTime sourceUpdatedAt, String payloadJson) {
    }

    record CustomerPageResult(int totalResults, int totalPages, List<CustomerPayload> customers) {
    }

    record TagPayload(String tagType, String sourceTagId, String groupId, String payloadJson) {
    }

    record OrderPayload(String tid, String yzOpenId, LocalDateTime sourceUpdatedAt, String payloadJson) {
    }

    record OrderPageResult(int totalResults, int totalPages, List<OrderPayload> orders) {
    }
}
