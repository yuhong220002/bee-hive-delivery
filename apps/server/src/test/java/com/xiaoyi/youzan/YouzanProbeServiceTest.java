package com.xiaoyi.youzan;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiaoyi.youzan.dto.YouzanProbeResultResponse;
import com.xiaoyi.youzan.dto.YouzanProbeSummaryResponse;
import com.xiaoyi.youzan.service.YouzanApiClient;
import com.xiaoyi.youzan.service.YouzanProbeService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

class YouzanProbeServiceTest {
    @Mock
    private YouzanApiClient youzanApiClient;

    private YouzanProbeService service;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        service = new YouzanProbeService(youzanApiClient);
        objectMapper = new ObjectMapper();
    }

    @Test
    void probeOrdersShouldReturnSuccessfulProbe() throws Exception {
        when(youzanApiClient.callFormApi(eq("system"), eq("youzan.trades.sold.get"), eq("4.0.4"), anyMap()))
            .thenReturn(objectMapper.readTree("{\"success\":true}"));

        YouzanProbeResultResponse result = service.probeOrders("system", null, null, 1, 10);

        assertTrue(result.success());
        assertEquals("orders", result.category());
        assertTrue(result.requestParams().containsKey("start_created"));
        assertTrue(result.responseBody().contains("success"));
    }

    @Test
    void probeCustomersShouldReturnFailureDetailsWhenApiFails() {
        when(youzanApiClient.callFormApi(eq("system"), eq("youzan.scrm.customer.list.phone"), eq("1.0.0"), anyMap()))
            .thenThrow(new RuntimeException("permission denied"));

        YouzanProbeResultResponse result = service.probeCustomers("system", "13800138000");

        assertFalse(result.success());
        assertEquals("permission denied", result.message());
    }

    @Test
    void probeCustomerListByYzOpenIdsShouldUseJsonBody() throws Exception {
        when(youzanApiClient.callJsonApi(eq("system"), eq("youzan.scrm.customer.list.yzopenid"), eq("1.0.0"), anyMap()))
            .thenReturn(objectMapper.readTree("{\"code\":200,\"success\":true}"));

        YouzanProbeResultResponse result = service.probeCustomerListByYzOpenIds(
            "system",
            "[\"yz-1\",\"yz-2\"]"
        );

        assertTrue(result.success());
        assertEquals("customer-list-yzopenid", result.category());
        assertEquals(false, result.requestParams().get("is_do_ext_point"));
    }

    @Test
    void probeCustomerListShouldUsePagingParameters() throws Exception {
        when(youzanApiClient.callFormApi(eq("system"), eq("youzan.scrm.customer.list"), eq("1.0.0"), anyMap()))
            .thenReturn(objectMapper.readTree("{\"code\":0}"));

        YouzanProbeResultResponse result = service.probeCustomerList("system", 2, 50, null);

        assertTrue(result.success());
        assertEquals("customer-list", result.category());
        assertEquals(2, result.requestParams().get("page_no"));
        assertEquals(50, result.requestParams().get("page_size"));
    }

    @Test
    void probeCustomerListShouldPassTagIdsWhenProvided() throws Exception {
        when(youzanApiClient.callFormApi(eq("system"), eq("youzan.scrm.customer.list"), eq("1.0.0"), anyMap()))
            .thenReturn(objectMapper.readTree("{\"code\":200,\"success\":true}"));

        YouzanProbeResultResponse result = service.probeCustomerList("system", 1, 20, "[10482227]");

        assertTrue(result.success());
        assertEquals("[10482227]", result.requestParams().get("tag_ids"));
    }

    @Test
    void probeCustomerListShouldPassAllSupportedFilters() throws Exception {
        when(youzanApiClient.callFormApi(eq("system"), eq("youzan.scrm.customer.list"), eq("1.0.0"), anyMap()))
            .thenReturn(objectMapper.readTree("{\"code\":200,\"success\":true}"));

        YouzanProbeResultResponse result = service.probeCustomerList(
            "system",
            (short) 1,
            1704067200L,
            1706745599L,
            3,
            50,
            1704067200L,
            1706745599L,
            "[10482227]",
            true
        );

        assertTrue(result.success());
        assertEquals((short) 1, result.requestParams().get("is_member"));
        assertEquals(1704067200L, result.requestParams().get("created_at_start"));
        assertEquals(1706745599L, result.requestParams().get("created_at_end"));
        assertEquals(1704067200L, result.requestParams().get("created_member_at_start"));
        assertEquals(1706745599L, result.requestParams().get("created_member_at_end"));
        assertEquals(true, result.requestParams().get("has_mobile"));
    }

    @Test
    void probeCustomerListShouldOmitOptionalFiltersWhenUnset() throws Exception {
        when(youzanApiClient.callFormApi(eq("system"), eq("youzan.scrm.customer.list"), eq("1.0.0"), anyMap()))
            .thenReturn(objectMapper.readTree("{\"code\":200,\"success\":true}"));

        YouzanProbeResultResponse result = service.probeCustomerList(
            "system",
            null,
            null,
            null,
            1,
            20,
            null,
            null,
            null,
            null
        );

        assertTrue(result.success());
        assertFalse(result.requestParams().containsKey("is_member"));
        assertFalse(result.requestParams().containsKey("created_at_start"));
        assertFalse(result.requestParams().containsKey("created_at_end"));
        assertFalse(result.requestParams().containsKey("created_member_at_start"));
        assertFalse(result.requestParams().containsKey("created_member_at_end"));
        assertFalse(result.requestParams().containsKey("has_mobile"));
    }

    @Test
    void probeExternalUserIdShouldUseYzOpenIdParameter() throws Exception {
        when(youzanApiClient.callFormApi(eq("system"), eq("youzan.users.customer.get.externalUserId"), eq("1.0.0"), anyMap()))
            .thenReturn(objectMapper.readTree("{\"data\":\"wm-test-id\"}"));

        YouzanProbeResultResponse result = service.probeExternalUserId("system", "yz-open-id-1");

        assertTrue(result.success());
        assertEquals("external-user-id", result.category());
        assertEquals("yz-open-id-1", result.requestParams().get("yz_open_id"));
    }

    @Test
    void probeCustomerDetailShouldUseJsonBody() throws Exception {
        when(youzanApiClient.callJsonApi(eq("system"), eq("youzan.scrm.customer.detail.get"), eq("1.0.1"), anyMap()))
            .thenReturn(objectMapper.readTree("{\"code\":200,\"success\":true}"));

        YouzanProbeResultResponse result = service.probeCustomerDetail(
            "system",
            "18366607767",
            2,
            "user_base,tags"
        );

        @SuppressWarnings("unchecked")
        Map<String, Object> accountInfo = (Map<String, Object>) result.requestParams().get("account_info");
        assertTrue(result.success());
        assertEquals("customer-detail", result.category());
        assertEquals("18366607767", accountInfo.get("account_id"));
        assertEquals(2, accountInfo.get("account_type"));
        assertEquals("user_base,tags", result.requestParams().get("fields"));
    }

    @Test
    void probeTagCategoryListShouldUsePagingParameters() throws Exception {
        when(youzanApiClient.callFormApi(eq("system"), eq("youzan.scrm.tag.category.list"), eq("1.0.1"), anyMap()))
            .thenReturn(objectMapper.readTree("{\"code\":200,\"success\":true}"));

        YouzanProbeResultResponse result = service.probeTagCategoryList("system", "隐私", 1, 50);

        assertTrue(result.success());
        assertEquals("tag-category-list", result.category());
        assertEquals("隐私", result.requestParams().get("tag_category_name"));
        assertEquals(1, result.requestParams().get("page"));
        assertEquals(50, result.requestParams().get("page_size"));
    }

    @Test
    void probeTagCategoryGetShouldUseCategoryId() throws Exception {
        when(youzanApiClient.callFormApi(eq("system"), eq("youzan.scrm.tag.category.get"), eq("1.0.0"), anyMap()))
            .thenReturn(objectMapper.readTree("{\"code\":200,\"success\":true}"));

        YouzanProbeResultResponse result = service.probeTagCategoryGet("system", 385954L);

        assertTrue(result.success());
        assertEquals("tag-category-get", result.category());
        assertEquals(385954L, result.requestParams().get("tag_category_id"));
    }

    @Test
    void probeAllShouldAggregateThreeResults() throws Exception {
        when(youzanApiClient.callFormApi(eq("system"), eq("youzan.trades.sold.get"), eq("4.0.4"), anyMap()))
            .thenReturn(objectMapper.readTree("{\"orders\":1}"));
        when(youzanApiClient.callFormApi(eq("system"), eq("youzan.scrm.customer.list.phone"), eq("1.0.0"), anyMap()))
            .thenReturn(objectMapper.readTree("{\"customers\":1}"));
        when(youzanApiClient.callFormApi(eq("system"), eq("youzan.scrm.tagrelation.query"), eq("1.0.0"), anyMap()))
            .thenReturn(objectMapper.readTree("{\"tags\":1}"));

        YouzanProbeSummaryResponse result = service.probeAll("system");

        assertTrue(result.orders().success());
        assertTrue(result.customers().success());
        assertTrue(result.tags().success());
    }
}
