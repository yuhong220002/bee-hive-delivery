package com.xiaoyi.juzi;

import com.xiaoyi.common.tenant.TenantContextAccessor;
import com.xiaoyi.juzi.controller.JuziBotController;
import com.xiaoyi.juzi.entity.JuziBot;
import com.xiaoyi.juzi.exception.JuziBotNotFoundException;
import com.xiaoyi.juzi.service.JuziBotService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;

class JuziBotControllerTest {
    @Mock
    private JuziBotService juziBotService;
    @Mock
    private TenantContextAccessor tenantContextAccessor;

    private JuziBotController controller;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        when(tenantContextAccessor.getRequiredTenantId()).thenReturn("tenant-a");
        controller = new JuziBotController(juziBotService, tenantContextAccessor);
    }

    @Test
    void detailShouldReturnOkWhenBotMissing() {
        when(juziBotService.getAllBots("tenant-a")).thenReturn(List.of());

        var response = controller.detail("missing");

        assertEquals(200, response.code());
        assertEquals(404, response.body().getCode());
    }

    @Test
    void configureShouldReturnOkWhenBotMissing() {
        when(juziBotService.configureBot("missing", null, null, null, null))
            .thenThrow(new JuziBotNotFoundException("机器人不存在"));

        var response = controller.configure("missing", null);

        assertEquals(200, response.code());
        assertEquals(404, response.body().getCode());
    }

    @Test
    void defaultBotShouldReturnOkWhenMissing() {
        when(juziBotService.getDefaultBot("tenant-a")).thenReturn(Optional.empty());

        var response = controller.defaultBot();

        assertEquals(200, response.code());
        assertEquals(404, response.body().getCode());
    }

    @Test
    void updateStatusShouldReturnOkWhenBotMissing() {
        doThrow(new JuziBotNotFoundException("机器人不存在")).when(juziBotService).updateBotStatus("missing", null);

        var response = controller.updateStatus("missing", null);

        assertEquals(200, response.code());
        assertEquals(404, response.body().getCode());
    }

    @Test
    void detailShouldReturnSuccessWhenFound() {
        JuziBot bot = new JuziBot();
        bot.setId("bot-1");
        bot.setImBotId("im-bot-1");
        bot.setBotName("bot");
        bot.setStatus(JuziBot.BotStatus.ACTIVE);
        when(juziBotService.getAllBots("tenant-a")).thenReturn(List.of(bot));

        var response = controller.detail("bot-1");

        assertEquals(200, response.code());
        assertEquals(0, response.body().getCode());
    }
}
