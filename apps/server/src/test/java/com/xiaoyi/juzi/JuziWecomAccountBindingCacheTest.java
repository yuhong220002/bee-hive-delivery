package com.xiaoyi.juzi;

import com.xiaoyi.juzi.service.JuziWecomAccountBindingCache;
import com.xiaoyi.juzi.service.JuziWecomAccountBindingService;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JuziWecomAccountBindingCacheTest {
    @Test
    void bindingCacheShouldPutGetAndInvalidate() {
        JuziWecomAccountBindingCache cache = new JuziWecomAccountBindingCache();
        JuziWecomAccountBindingService.BindingTarget bindingTarget = new JuziWecomAccountBindingService.BindingTarget(
            "binding-1",
            "tenant-a",
            "bot-1",
            "wxid-1",
            "wecom-1",
            "bot-name-1",
            "token-a",
            null,
            com.xiaoyi.juzi.entity.JuziWecomAccountBinding.AccountStatus.ACTIVE
        );

        cache.putBinding("tenant-a", "bot-1", bindingTarget);
        assertTrue(cache.getBinding("tenant-a", "bot-1").isPresent());
        assertEquals("tenant-a", cache.getBinding("tenant-a", "bot-1").get().tenantId());

        cache.invalidateBinding("tenant-a", "bot-1");
        assertTrue(cache.getBinding("tenant-a", "bot-1").isEmpty());
    }

    @Test
    void sendTokenCacheShouldPutGetAndInvalidate() {
        JuziWecomAccountBindingCache cache = new JuziWecomAccountBindingCache();

        cache.putSendToken("tenant-a", "token-1");
        assertTrue(cache.getSendToken("tenant-a").isPresent());
        assertEquals("token-1", cache.getSendToken("tenant-a").get());

        cache.invalidateSendToken("tenant-a");
        assertTrue(cache.getSendToken("tenant-a").isEmpty());
    }
}
