package com.xiaoyi.juzi.spi;

/**
 * 客户上下文数据提供者 SPI。
 * <p>
 * 重要安全约束：provide() 返回的内容将注入到 LLM Prompt 中，
 * 属于不可信数据区域。禁止在返回值中包含 XML 标签或伪指令。
 * 系统会对最终输出做 XML 转义，但提供者应尽量返回纯文本 key-value 格式。
 */
public interface CustomerContextDataProvider {
    String provide(String tenantId, String externalUserId, String conversationId);

    default int order() {
        return 100;
    }
}
