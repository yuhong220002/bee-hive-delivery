package com.xiaoyi.aimodel;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import com.xiaoyi.aimodel.entity.AiModel;
import com.xiaoyi.aimodel.entity.AiProvider;
import com.xiaoyi.aimodel.enums.AiProviderType;
import com.xiaoyi.aimodel.service.AiChatRequest;
import com.xiaoyi.aimodel.service.AiInvocationAdapter;
import com.xiaoyi.aimodel.service.AiProviderInvoker;
import com.xiaoyi.aimodel.service.AiProviderInvokerRegistry;
import com.xiaoyi.aimodel.service.OpenAiCompatibleInvoker;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * 调用适配层单元测试。
 * 
 * 注意：Anthropic 和 Gemini 的调用器现在使用 LangChain4j 官方模块，
 * 需要真实的 API Key 才能测试，因此这里只测试 OpenAI 兼容协议和路由逻辑。
 */
class AiInvocationAdapterTest {

    private HttpServer openAiMockServer;

    @BeforeEach
    void setUp() {
        // No mock setup needed for LangChain4j based invokers
    }

    @AfterEach
    void tearDown() {
        if (openAiMockServer != null) {
            openAiMockServer.stop(0);
        }
    }

    @Test
    void invoke_openAiCompatible_success() throws IOException {
        openAiMockServer = HttpServer.create(new InetSocketAddress(0), 0);
        openAiMockServer.createContext("/", this::handleOpenAiResponse);
        openAiMockServer.start();

        OpenAiCompatibleInvoker invoker = new OpenAiCompatibleInvoker();
        String result = invoker.invoke(
            provider(AiProviderType.OPENAI_COMPATIBLE, "http://localhost:" + openAiMockServer.getAddress().getPort() + "/v1"),
            model("gpt-test"),
            "sk-test",
            AiChatRequest.fromPrompt("openai", "gpt-test", "hello", 0.2d, null)
        );

        assertEquals("openai-ok", result);
    }

    @Test
    void adapter_shouldRouteByRegistry() {
        AiProviderInvoker fixedInvoker = new AiProviderInvoker() {
            @Override
            public AiProviderType providerType() {
                return AiProviderType.OPENAI_COMPATIBLE;
            }

            @Override
            public String invoke(AiProvider provider, AiModel model, String apiKey, AiChatRequest request) {
                return "routed-ok";
            }
        };

        AiProviderInvokerRegistry registry = new AiProviderInvokerRegistry(List.of(fixedInvoker));
        AiInvocationAdapter adapter = new AiInvocationAdapter(registry);

        String result = adapter.invoke(
            provider(AiProviderType.OPENAI_COMPATIBLE, "https://mock.local/v1"),
            model("gpt-test"),
            "sk",
            AiChatRequest.fromPrompt("openai", "gpt-test", "hello", 0.1d, null)
        );

        assertEquals("routed-ok", result);
    }

    @Test
    void adapter_shouldRouteAnthropicByRegistry() {
        AiProviderInvoker mockAnthropicInvoker = new AiProviderInvoker() {
            @Override
            public AiProviderType providerType() {
                return AiProviderType.ANTHROPIC_COMPATIBLE;
            }

            @Override
            public String invoke(AiProvider provider, AiModel model, String apiKey, AiChatRequest request) {
                return "anthropic-routed-ok";
            }
        };

        AiProviderInvokerRegistry registry = new AiProviderInvokerRegistry(List.of(mockAnthropicInvoker));
        AiInvocationAdapter adapter = new AiInvocationAdapter(registry);

        String result = adapter.invoke(
            provider(AiProviderType.ANTHROPIC_COMPATIBLE, "https://mock.anthropic.local/v1"),
            model("claude-3-5-sonnet"),
            "sk-ant",
            AiChatRequest.fromPrompt("anthropic", "claude-3-5-sonnet", "hello", 0.5d, null)
        );

        assertEquals("anthropic-routed-ok", result);
    }

    @Test
    void adapter_shouldRouteGeminiByRegistry() {
        AiProviderInvoker mockGeminiInvoker = new AiProviderInvoker() {
            @Override
            public AiProviderType providerType() {
                return AiProviderType.GEMINI_COMPATIBLE;
            }

            @Override
            public String invoke(AiProvider provider, AiModel model, String apiKey, AiChatRequest request) {
                return "gemini-routed-ok";
            }
        };

        AiProviderInvokerRegistry registry = new AiProviderInvokerRegistry(List.of(mockGeminiInvoker));
        AiInvocationAdapter adapter = new AiInvocationAdapter(registry);

        String result = adapter.invoke(
            provider(AiProviderType.GEMINI_COMPATIBLE, "https://mock.gemini.local/v1beta"),
            model("gemini-2.5-flash"),
            "sk-gem",
            AiChatRequest.fromPrompt("google", "gemini-2.5-flash", "hello", null, null)
        );

        assertEquals("gemini-routed-ok", result);
    }

    private void handleOpenAiResponse(HttpExchange exchange) throws IOException {
        String body = """
            {
              "id": "chatcmpl-test",
              "object": "chat.completion",
              "created": 1730000000,
              "model": "gpt-test",
              "choices": [
                {
                  "index": 0,
                  "message": {"role": "assistant", "content": "openai-ok"},
                  "finish_reason": "stop"
                }
              ],
              "usage": {
                "prompt_tokens": 1,
                "completion_tokens": 1,
                "total_tokens": 2
              }
            }
            """;
        exchange.getResponseHeaders().put("Content-Type", java.util.List.of("application/json"));
        exchange.sendResponseHeaders(200, body.getBytes().length);
        try (OutputStream out = exchange.getResponseBody()) {
            out.write(body.getBytes());
        }
    }

    private AiProvider provider(AiProviderType type, String baseUrl) {
        AiProvider provider = new AiProvider();
        provider.setProviderCode("provider-test");
        provider.setProviderType(type);
        provider.setBaseUrl(baseUrl);
        provider.setTimeoutSeconds(3);
        return provider;
    }

    private AiModel model(String modelCode) {
        AiModel model = new AiModel();
        model.setModelCode(modelCode);
        model.setOutputLimit(1024);
        return model;
    }
}
