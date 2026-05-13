package com.xiaoyi.juzi.service;

import com.xiaoyi.juzi.spi.CustomerContextDataProvider;
import jakarta.inject.Singleton;
import lombok.RequiredArgsConstructor;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Singleton
@RequiredArgsConstructor
public class JuziCustomerContextService {
    private static final String CONTEXT_BEGIN = "== CUSTOMER_CONTEXT ==";
    private static final String CONTEXT_END = "== END CUSTOMER_CONTEXT ==";
    private static final int MAX_CONTEXT_LENGTH = 2000;

    private final List<CustomerContextDataProvider> dataProviders;

    public String buildContext(String tenantId, String externalUserId, String conversationId) {
        if (dataProviders == null || dataProviders.isEmpty()) {
            return null;
        }

        List<String> sections = new ArrayList<>();
        dataProviders.stream()
            .sorted(Comparator.comparingInt(CustomerContextDataProvider::order))
            .map(provider -> provider.provide(tenantId, externalUserId, conversationId))
            .filter(section -> section != null && !section.isBlank())
            .forEach(sections::add);

        if (sections.isEmpty()) {
            return null;
        }

        StringBuilder builder = new StringBuilder(CONTEXT_BEGIN).append('\n');
        for (String section : sections) {
            builder.append(section.strip()).append('\n');
        }
        builder.append(CONTEXT_END);
        return withSizeBudget(builder.toString());
    }

    private String withSizeBudget(String rawContext) {
        if (rawContext == null || rawContext.length() <= MAX_CONTEXT_LENGTH) {
            return rawContext;
        }

        String truncatedTail = "\ncontext_truncated: true\n" + CONTEXT_END;
        int maxPrefixLength = MAX_CONTEXT_LENGTH - truncatedTail.length();
        if (maxPrefixLength <= CONTEXT_BEGIN.length() + 1) {
            return CONTEXT_BEGIN + truncatedTail;
        }

        String prefix = rawContext.substring(0, maxPrefixLength);
        int lastLineBreak = prefix.lastIndexOf('\n');
        if (lastLineBreak > 0) {
            prefix = prefix.substring(0, lastLineBreak);
        }
        return prefix + truncatedTail;
    }
}
