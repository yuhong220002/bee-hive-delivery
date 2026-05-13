package com.xiaoyi.juzi;

import com.xiaoyi.juzi.service.JuziCustomerContextService;
import com.xiaoyi.juzi.spi.CustomerContextDataProvider;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertNull;

class JuziCustomerContextServiceTest {
    @Test
    void shouldComposeOrderedContextSections() {
        JuziCustomerContextService service = new JuziCustomerContextService(List.of(
            provider(20, "customer_tags: 无"),
            provider(10, "customer_mapping_status: unmapped"),
            provider(30, "orders_capability: unavailable")
        ));

        String context = service.buildContext("tenant-a", "u-1", "c-1");

        assertEquals(
            "== CUSTOMER_CONTEXT ==\n"
                + "customer_mapping_status: unmapped\n"
                + "customer_tags: 无\n"
                + "orders_capability: unavailable\n"
                + "== END CUSTOMER_CONTEXT ==",
            context
        );
    }

    @Test
    void shouldReturnNullWhenNoProviderData() {
        JuziCustomerContextService service = new JuziCustomerContextService(List.of(
            provider(10, "  "),
            provider(20, null)
        ));

        assertNull(service.buildContext("tenant-a", "u-1", "c-1"));
    }

    @Test
    void shouldApplySizeBudgetWhenContextTooLarge() {
        String longValue = "k:" + "v".repeat(5000);
        JuziCustomerContextService service = new JuziCustomerContextService(List.of(provider(10, longValue)));

        String context = service.buildContext("tenant-a", "u-1", "c-1");

        assertTrue(context.length() <= 2000);
        assertTrue(context.contains("context_truncated: true"));
        assertTrue(context.endsWith("== END CUSTOMER_CONTEXT =="));
    }

    private static CustomerContextDataProvider provider(int order, String value) {
        return new CustomerContextDataProvider() {
            @Override
            public String provide(String tenantId, String externalUserId, String conversationId) {
                return value;
            }

            @Override
            public int order() {
                return order;
            }
        };
    }
}
