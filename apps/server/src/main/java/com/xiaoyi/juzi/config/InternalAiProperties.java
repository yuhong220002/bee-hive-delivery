package com.xiaoyi.juzi.config;

import io.micronaut.context.annotation.ConfigurationProperties;
import lombok.Getter;
import lombok.Setter;

/**
 * 内部 AI 调用配置属性
 * <p>
 * 定义默认的 Agent 配置参数，当句子账户未绑定 Agent 时使用。
 */
@ConfigurationProperties("juzi.internal-ai")
@Getter
@Setter
public class InternalAiProperties {

    /**
     * 默认模型编码（当无 Agent 绑定时使用）
     */
    private String defaultModelCode = "deepseek-chat";

    /**
     * 默认系统提示词
     */
    private String defaultSystemPrompt = "你是一个智能助手，请用简洁、友好的语言回答用户的问题。";

    /**
     * 默认最大历史消息数量
     */
    private int defaultMaxHistoryMessages = 20;

    /**
     * 调用失败时的降级错误消息
     */
    private String fallbackErrorMessage = "抱歉，服务暂时不可用，请稍后重试。";

    /**
     * 默认温度参数
     */
    private Double defaultTemperature = 0.7;

    private Integer defaultMaxTokens = 2048;
}
