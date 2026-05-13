package com.xiaoyi.youzan.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.xiaoyi.youzan.entity.YouzanCredential;
import io.micronaut.scheduling.TaskExecutors;
import jakarta.inject.Singleton;
import jakarta.inject.Named;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.time.LocalDateTime;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;

@Slf4j
@Singleton
public class DefaultYouzanManualSyncGateway implements YouzanManualSyncGateway {
    private static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private final YouzanApiClient youzanApiClient;
    private final ExecutorService blockingExecutor;

    public DefaultYouzanManualSyncGateway(
        YouzanApiClient youzanApiClient,
        @Named(TaskExecutors.BLOCKING) ExecutorService blockingExecutor
    ) {
        this.youzanApiClient = youzanApiClient;
        this.blockingExecutor = blockingExecutor;
    }

    @Override
    public List<CustomerPayload> fetchCustomers(YouzanCredential credential) {
        List<CustomerPayload> result = new ArrayList<>();
        CustomerPageSeed seed = resolveCustomerPageSeed(credential);
        int pageNo = 1;
        int total = readInt(seed.response(), "/data/total");
        JsonNode response = seed.response();
        int lastPageSize = 0;
        String stopReason = "unknown";
        while (response != null) {
            if (pageNo == 1 || pageNo % 100 == 0) {
                logResponseShape("youzan.scrm.customer.list", response, List.of(
                    new String[]{"data", "record_list"},
                    new String[]{"data", "list"},
                    new String[]{"record_list"},
                    new String[]{"list"}
                ));
            }
            List<JsonNode> items = toNodeList(extractFirstArray(response, List.of(
                new String[]{"data", "record_list"},
                new String[]{"data", "list"},
                new String[]{"record_list"},
                new String[]{"list"}
            )));
            lastPageSize = items.size();
            for (JsonNode item : items) {
                String yzOpenId = firstText(item, "/yz_open_id", "/user/yz_open_id", "/user/open_id");
                if (yzOpenId != null) {
                    result.add(new CustomerPayload(yzOpenId, firstText(item, "/mobile", "/user/mobile"), parseDateTime(item, "/updated_at", "/created_at"), item.toString()));
                }
            }
            if (items.isEmpty()) {
                stopReason = "empty-page";
                break;
            }
            if (total > 0 && pageNo * seed.pageSize() >= total) {
                stopReason = "reached-total";
                break;
            }
            pageNo++;
            response = fetchCustomerPage(credential, pageNo, seed.pageSize());
        }
        log.info("youzan customer parse result parsedCount={} pageSize={} total={} finalPage={} finalPageSize={} stopReason={}", result.size(), seed.pageSize(), total, pageNo, lastPageSize, stopReason);
        return result;
    }

    @Override
    public CustomerPageResult fetchCustomersByCreated(
        YouzanCredential credential,
        LocalDateTime startCreated,
        LocalDateTime endCreated,
        int pageNo,
        int pageSize
    ) {
        List<CustomerPayload> customers = new ArrayList<>();
        int sourceStartPage = ((pageNo - 1) * pageSize) / 50 + 1;
        int remaining = pageSize;
        JsonNode response = null;
        while (remaining > 0) {
            int currentSourcePageSize = Math.min(remaining, 50);
            response = fetchCustomerPage(
                credential,
                sourceStartPage,
                currentSourcePageSize,
                null,
                toEpochSeconds(startCreated),
                toEpochSeconds(endCreated),
                null,
                null,
                null,
                null
            );
            List<CustomerPayload> pageCustomers = mapCustomerPage(response);
            customers.addAll(pageCustomers);
            if (pageCustomers.size() < currentSourcePageSize) {
                break;
            }
            remaining -= currentSourcePageSize;
            sourceStartPage++;
        }
        if (response == null) {
            response = fetchCustomerPage(
                credential,
                1,
                1,
                null,
                toEpochSeconds(startCreated),
                toEpochSeconds(endCreated),
                null,
                null,
                null,
                null
            );
        }
        int total = readInt(response, "/data/total");
        int normalizedTotal = total > 0 ? total : customers.size();
        int totalPages = normalizedTotal <= 0 ? 0 : (int) Math.ceil(normalizedTotal / (double) pageSize);
        return new CustomerPageResult(normalizedTotal, totalPages, customers);
    }

    @Override
    public List<CustomerPayload> fetchCustomersByYzOpenIds(YouzanCredential credential, java.util.Set<String> yzOpenIds) {
        if (yzOpenIds == null || yzOpenIds.isEmpty()) {
            return List.of();
        }
        JsonNode response = youzanApiClient.callJsonApi(
            credential.getTenantId(),
            "youzan.scrm.customer.list.yzopenid",
            "1.0.0",
            Map.of(
                "yz_open_ids", yzOpenIds,
                "is_do_ext_point", false
            )
        );
        logResponseShape("youzan.scrm.customer.list.yzopenid.batch", response, java.util.Collections.singletonList(
            new String[]{"data"}
        ));
        return mapCustomerDetailBatch(response);
    }

    @Override
    public String fetchExternalUserid(YouzanCredential credential, String yzOpenId) {
        JsonNode response = youzanApiClient.callFormApi(credential.getTenantId(), "youzan.users.customer.get.externalUserId", "1.0.0", java.util.Map.of("yz_open_id", yzOpenId));
        return firstText(response, "/data/external_userid", "/response/external_userid", "/external_userid");
    }

    @Override
    public List<TagPayload> fetchTags(YouzanCredential credential) {
        JsonNode response = youzanApiClient.callFormApi(credential.getTenantId(), "youzan.scrm.tag.category.list", "1.0.1", java.util.Map.of("page", 1, "page_size", 200));
        logResponseShape("youzan.scrm.tag.category.list", response, List.of(
            new String[]{"data", "list"},
            new String[]{"list"}
        ));
        List<TagPayload> result = new ArrayList<>();
        for (JsonNode item : extractArray(response, "data", "list")) {
            String groupId = firstText(item, "/id", "/tag_category_id");
            if (groupId != null) {
                result.add(new TagPayload("GROUP", groupId, null, item.toString()));
            }
            for (JsonNode tag : extractArray(item, "tags")) {
                String tagId = firstText(tag, "/id", "/tag_id");
                if (tagId != null) {
                    result.add(new TagPayload("TAG", tagId, groupId, tag.toString()));
                }
            }
        }
        log.info("youzan tag parse result parsedCount={}", result.size());
        return result;
    }

    @Override
    public List<OrderPayload> fetchOrders(YouzanCredential credential) {
        List<OrderPayload> result = new ArrayList<>();
        if (useFullHistoryOrderMode()) {
            YearMonth start = resolveStartMonth();
            YearMonth end = resolveEndMonth();
            YearMonth cursor = start;
            while (!cursor.isAfter(end)) {
                result.addAll(fetchOrderWindow(credential, cursor));
                cursor = cursor.plusMonths(1);
            }
            log.info("youzan order parse result parsedCount={} mode=full-history", result.size());
            return result;
        }

        int pageNo = 1;
        JsonNode response = fetchOrderPage(credential, pageNo, 100);
        int total = readInt(response, "/data/total_results");
        result.addAll(mapOrderPage(response));
        int totalPages = total <= 0 ? 1 : (int) Math.ceil(total / 100.0);
        if (totalPages > 1) {
            List<CompletableFuture<List<OrderPayload>>> futures = new ArrayList<>();
            for (int currentPage = 2; currentPage <= totalPages; currentPage++) {
                final int targetPage = currentPage;
                futures.add(CompletableFuture.supplyAsync(
                    () -> mapOrderPage(fetchOrderPage(credential, targetPage, 100)),
                    blockingExecutor
                ));
            }
            for (CompletableFuture<List<OrderPayload>> future : futures) {
                result.addAll(future.join());
            }
        }
        log.info("youzan order parse result parsedCount={} total={} totalPages={}", result.size(), total, totalPages);
        return result;
    }

    @Override
    public OrderPageResult fetchOrdersByCreated(
        YouzanCredential credential,
        LocalDateTime startCreated,
        LocalDateTime endCreated,
        int pageNo,
        int pageSize
    ) {
        JsonNode response = fetchOrderPageByCreated(credential, pageNo, pageSize, startCreated, endCreated);
        List<OrderPayload> orders = mapOrderPage(response);
        int total = readInt(response, "/data/total_results");
        int normalizedTotal = total > 0 ? total : orders.size();
        int totalPages = normalizedTotal <= 0 ? 0 : (int) Math.ceil(normalizedTotal / (double) pageSize);
        return new OrderPageResult(normalizedTotal, totalPages, orders);
    }

    @Override
    public OrderPayload fetchOrderDetail(YouzanCredential credential, String tid) {
        JsonNode response = youzanApiClient.callFormApi(
            credential.getTenantId(),
            "youzan.trade.get",
            "4.0.0",
            Map.of("tid", tid)
        );
        logResponseShape("youzan.trade.get.tid-" + tid, response, List.of(
            new String[]{"data", "full_order_info"},
            new String[]{"data", "order"},
            new String[]{"full_order_info"},
            new String[]{"order"}
        ));
        return mapOrderDetail(response, tid);
    }

    private List<OrderPayload> fetchOrderWindow(YouzanCredential credential, YearMonth month) {
        List<OrderPayload> result = new ArrayList<>();
        int pageNo = 1;
        JsonNode response = fetchOrderPageByCreated(credential, pageNo, 100, month);
        int total = readInt(response, "/data/total_results");
        result.addAll(mapOrderPage(response));
        int totalPages = total <= 0 ? 1 : (int) Math.ceil(total / 100.0);
        if (totalPages > 1) {
            List<CompletableFuture<List<OrderPayload>>> futures = new ArrayList<>();
            for (int currentPage = 2; currentPage <= totalPages; currentPage++) {
                final int targetPage = currentPage;
                futures.add(CompletableFuture.supplyAsync(
                    () -> mapOrderPage(fetchOrderPageByCreated(credential, targetPage, 100, month)),
                    blockingExecutor
                ));
            }
            for (CompletableFuture<List<OrderPayload>> future : futures) {
                result.addAll(future.join());
            }
        }
        log.info("youzan order month parsed yearMonth={} parsedCount={} total={} totalPages={}", month, result.size(), total, totalPages);
        return result;
    }

    private CustomerPageSeed resolveCustomerPageSeed(YouzanCredential credential) {
        for (int pageSize : List.of(50, 20)) {
            JsonNode response = fetchCustomerPage(credential, 1, pageSize);
            List<JsonNode> items = toNodeList(extractFirstArray(response, List.of(
                new String[]{"data", "record_list"},
                new String[]{"data", "list"},
                new String[]{"record_list"},
                new String[]{"list"}
            )));
            if (!items.isEmpty() && response.path("success").asBoolean(false)) {
                return new CustomerPageSeed(pageSize, response);
            }
            logResponseShape("youzan.scrm.customer.list.page-size-test-" + pageSize, response, List.of(
                new String[]{"data", "record_list"},
                new String[]{"data", "list"},
                new String[]{"record_list"},
                new String[]{"list"}
            ));
        }
        return new CustomerPageSeed(20, fetchCustomerPage(credential, 1, 20));
    }

    private JsonNode fetchCustomerPage(YouzanCredential credential, int pageNo, int pageSize) {
        return fetchCustomerPage(credential, pageNo, pageSize, null, null, null, null, null, null, null);
    }

    private List<CustomerPayload> mapCustomerPage(JsonNode response) {
        List<CustomerPayload> result = new ArrayList<>();
        List<JsonNode> items = toNodeList(extractFirstArray(response, List.of(
            new String[]{"data", "record_list"},
            new String[]{"data", "list"},
            new String[]{"record_list"},
            new String[]{"list"}
        )));
        for (JsonNode item : items) {
            String yzOpenId = firstText(item, "/yz_open_id", "/user/yz_open_id", "/user/open_id");
            if (yzOpenId != null) {
                result.add(new CustomerPayload(yzOpenId, firstText(item, "/mobile", "/user/mobile"), parseDateTime(item, "/updated_at", "/created_at"), item.toString()));
            }
        }
        return result;
    }

    private List<CustomerPayload> mapCustomerDetailBatch(JsonNode response) {
        List<CustomerPayload> result = new ArrayList<>();
        List<JsonNode> items = toNodeList(extractFirstArray(response, java.util.Collections.singletonList(
            new String[]{"data"}
        )));
        for (JsonNode item : items) {
            String yzOpenId = firstText(item, "/yz_open_id");
            if (yzOpenId != null) {
                result.add(new CustomerPayload(
                    yzOpenId,
                    firstText(item, "/social_info/mobile", "/mobile"),
                    parseDateTimeOrEpochMillis(item, "/updated_time", "/created_time"),
                    item.toString()
                ));
            }
        }
        return result;
    }

    private JsonNode fetchCustomerPage(
        YouzanCredential credential,
        int pageNo,
        int pageSize,
        Short isMember,
        Long createdAtStart,
        Long createdAtEnd,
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
        params.put("page_no", pageNo);
        params.put("page_size", pageSize);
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
        return youzanApiClient.callFormApi(
            credential.getTenantId(),
            "youzan.scrm.customer.list",
            "1.0.0",
            params
        );
    }

    private JsonNode fetchOrderPage(YouzanCredential credential, int pageNo, int pageSize) {
        JsonNode response = youzanApiClient.callFormApi(
            credential.getTenantId(),
            "youzan.trades.sold.get",
            "4.0.4",
            Map.of(
                "page_no", pageNo,
                "page_size", pageSize,
                "start_update", LocalDateTime.now().minusYears(1).format(DATE_TIME_FORMATTER),
                "end_update", LocalDateTime.now().format(DATE_TIME_FORMATTER)
            )
        );
        logResponseShape("youzan.trades.sold.get.page-" + pageNo, response, List.of(
            new String[]{"data", "full_order_info_list"},
            new String[]{"data", "list"},
            new String[]{"full_order_info_list"},
            new String[]{"list"}
        ));
        return response;
    }

    private JsonNode fetchOrderPageByCreated(YouzanCredential credential, int pageNo, int pageSize, YearMonth month) {
        LocalDateTime start = month.atDay(1).atStartOfDay();
        LocalDateTime end = month.atEndOfMonth().atTime(23, 59, 59);
        return fetchOrderPageByCreated(credential, pageNo, pageSize, start, end);
    }

    private JsonNode fetchOrderPageByCreated(
        YouzanCredential credential,
        int pageNo,
        int pageSize,
        LocalDateTime start,
        LocalDateTime end
    ) {
        JsonNode response = youzanApiClient.callFormApi(
            credential.getTenantId(),
            "youzan.trades.sold.get",
            "4.0.4",
            Map.of(
                "page_no", pageNo,
                "page_size", pageSize,
                "start_created", start.format(DATE_TIME_FORMATTER),
                "end_created", end.format(DATE_TIME_FORMATTER)
            )
        );
        logResponseShape("youzan.trades.sold.get.created-" + start.toLocalDate() + "-" + end.toLocalDate() + "-page-" + pageNo, response, List.of(
            new String[]{"data", "full_order_info_list"},
            new String[]{"data", "list"},
            new String[]{"full_order_info_list"},
            new String[]{"list"}
        ));
        return response;
    }

    private List<OrderPayload> mapOrderPage(JsonNode response) {
        List<OrderPayload> result = new ArrayList<>();
        List<JsonNode> items = toNodeList(extractFirstArray(response, List.of(
            new String[]{"data", "full_order_info_list"},
            new String[]{"data", "list"},
            new String[]{"full_order_info_list"},
            new String[]{"list"}
        )));
        for (JsonNode item : items) {
            JsonNode orderNode = item.path("full_order_info");
            if (orderNode.isMissingNode() || orderNode.isNull()) {
                orderNode = item;
            }
            String tid = firstText(orderNode, "/tid", "/order_info/tid");
            if (tid != null) {
                result.add(new OrderPayload(
                    tid,
                    firstText(orderNode, "/buyer_open_id", "/yz_open_id", "/buyer_info/yz_open_id"),
                    parseDateTime(orderNode, "/update_time", "/updated_time", "/created", "/created_time", "/order_info/update_time", "/order_info/created"),
                    orderNode.toString()
                ));
            }
        }
        return result;
    }

    private OrderPayload mapOrderDetail(JsonNode response, String requestedTid) {
        JsonNode orderNode = response.at("/data/full_order_info");
        if (orderNode.isMissingNode() || orderNode.isNull()) {
            orderNode = response.at("/data/order");
        }
        if (orderNode.isMissingNode() || orderNode.isNull()) {
            orderNode = response.at("/full_order_info");
        }
        if (orderNode.isMissingNode() || orderNode.isNull()) {
            orderNode = response.at("/order");
        }
        if (orderNode.isMissingNode() || orderNode.isNull() || orderNode.isValueNode()) {
            orderNode = response;
        }
        String tid = firstText(orderNode, "/tid", "/order_info/tid");
        String normalizedTid = (tid == null || tid.isBlank()) ? requestedTid : tid;
        return new OrderPayload(
            normalizedTid,
            firstText(orderNode, "/buyer_open_id", "/yz_open_id", "/buyer_info/yz_open_id"),
            parseDateTime(orderNode, "/update_time", "/updated_time", "/created", "/created_time", "/order_info/update_time", "/order_info/created"),
            orderNode.toString()
        );
    }

    private Iterable<JsonNode> extractArray(JsonNode root, String... fieldNames) {
        JsonNode current = root;
        for (String fieldName : fieldNames) {
            current = current.path(fieldName);
        }
        if (current.isArray()) {
            return current;
        }
        return List.of();
    }

    private Iterable<JsonNode> extractFirstArray(JsonNode root, List<String[]> candidates) {
        for (String[] candidate : candidates) {
            Iterable<JsonNode> array = extractArray(root, candidate);
            if (array.iterator().hasNext()) {
                return array;
            }
        }
        return List.of();
    }

    private List<JsonNode> toNodeList(Iterable<JsonNode> iterable) {
        List<JsonNode> result = new ArrayList<>();
        for (JsonNode node : iterable) {
            result.add(node);
        }
        return result;
    }

    private String firstText(JsonNode node, String... pointers) {
        for (String pointer : pointers) {
            JsonNode value = node.at(pointer);
            if (!value.isMissingNode() && !value.isNull() && !value.asText().isBlank()) {
                return value.asText();
            }
        }
        return null;
    }

    private LocalDateTime parseDateTime(JsonNode node, String... pointers) {
        for (String pointer : pointers) {
            JsonNode value = node.at(pointer);
            if (!value.isMissingNode() && !value.isNull()) {
                String text = value.asText();
                if (text != null && !text.isBlank()) {
                    try {
                        return LocalDateTime.parse(text, DATE_TIME_FORMATTER);
                    } catch (RuntimeException ignored) {
                    }
                }
            }
        }
        return LocalDateTime.now();
    }

    private LocalDateTime parseDateTimeOrEpochMillis(JsonNode node, String... pointers) {
        for (String pointer : pointers) {
            JsonNode value = node.at(pointer);
            if (value.isMissingNode() || value.isNull()) {
                continue;
            }
            if (value.isNumber()) {
                long raw = value.asLong();
                long epochMillis = raw > 9999999999L ? raw : raw * 1000;
                return LocalDateTime.ofInstant(Instant.ofEpochMilli(epochMillis), ZoneOffset.ofHours(8));
            }
            String text = value.asText();
            if (text != null && !text.isBlank()) {
                try {
                    return LocalDateTime.parse(text, DATE_TIME_FORMATTER);
                } catch (RuntimeException ignored) {
                    try {
                        long raw = Long.parseLong(text);
                        long epochMillis = raw > 9999999999L ? raw : raw * 1000;
                        return LocalDateTime.ofInstant(Instant.ofEpochMilli(epochMillis), ZoneOffset.ofHours(8));
                    } catch (RuntimeException ignoredAgain) {
                    }
                }
            }
        }
        return LocalDateTime.now();
    }

    private int readInt(JsonNode node, String pointer) {
        JsonNode value = node.at(pointer);
        if (value.isInt() || value.isLong()) {
            return value.asInt();
        }
        if (!value.isMissingNode() && !value.isNull()) {
            try {
                return Integer.parseInt(value.asText());
            } catch (RuntimeException ignored) {
            }
        }
        return -1;
    }

    private long toEpochSeconds(LocalDateTime value) {
        return value.toEpochSecond(ZoneOffset.ofHours(8));
    }

    private void logResponseShape(String apiName, JsonNode response, List<String[]> candidates) {
        JsonNode dataNode = response.path("data");
        List<String> dataFields = new ArrayList<>();
        Iterator<String> iterator = dataNode.fieldNames();
        while (iterator.hasNext()) {
            dataFields.add(iterator.next());
        }

        List<String> summaries = new ArrayList<>();
        for (String[] candidate : candidates) {
            JsonNode node = response;
            for (String fieldName : candidate) {
                node = node.path(fieldName);
            }
            String path = String.join(".", candidate);
            if (node.isArray()) {
                JsonNode first = node.size() > 0 ? node.get(0) : null;
                List<String> firstFields = new ArrayList<>();
                if (first != null && first.isObject()) {
                    Iterator<String> firstIterator = first.fieldNames();
                    while (firstIterator.hasNext()) {
                        firstFields.add(firstIterator.next());
                    }
                }
                summaries.add(path + ":size=" + node.size() + ",firstFields=" + firstFields);
            } else {
                summaries.add(path + ":not-array");
            }
        }

        log.info(
            "youzan response shape api={} traceId={} code={} success={} message={} total={} totalResults={} dataFields={} candidates={}",
            apiName,
            firstText(response, "/trace_id"),
            firstText(response, "/code"),
            response.path("success").asText(),
            firstText(response, "/message", "/msg", "/err_msg", "/sub_msg"),
            firstText(response, "/data/total"),
            firstText(response, "/data/total_results"),
            dataFields,
            summaries
        );
    }

    private boolean useFullHistoryOrderMode() {
        return "full-history".equalsIgnoreCase(System.getProperty("manual.youzan.order.mode", "recent-update"));
    }

    private YearMonth resolveStartMonth() {
        return parseYearMonth(System.getProperty("manual.youzan.order.start-month"), YearMonth.of(2020, 1));
    }

    private YearMonth resolveEndMonth() {
        return parseYearMonth(System.getProperty("manual.youzan.order.end-month"), YearMonth.now());
    }

    private YearMonth parseYearMonth(String value, YearMonth fallback) {
        if (value == null || value.isBlank()) {
            return fallback;
        }
        try {
            return YearMonth.parse(value);
        } catch (RuntimeException ignored) {
            return fallback;
        }
    }

    private record CustomerPageSeed(int pageSize, JsonNode response) {
    }
}
