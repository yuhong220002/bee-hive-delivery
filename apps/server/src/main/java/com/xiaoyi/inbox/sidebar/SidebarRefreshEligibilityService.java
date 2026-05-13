package com.xiaoyi.inbox.sidebar;

import com.xiaoyi.chat.entity.ChatMessage;
import com.xiaoyi.chat.entity.ChatMessageDirection;
import com.xiaoyi.chat.entity.ChatSenderRole;
import jakarta.inject.Singleton;

import java.util.Locale;
import java.util.Set;

@Singleton
public class SidebarRefreshEligibilityService {
    private static final Set<String> LOW_VALUE_WHITELIST = Set.of(
        "嗯",
        "哦",
        "好的",
        "收到",
        "ok",
        "1",
        "？",
        "?",
        "👌",
        "👍"
    );
    private static final Set<String> LOW_VALUE_KEYWORDS = Set.of(
        "退款",
        "退货",
        "发票",
        "订单",
        "物流",
        "快递",
        "催",
        "优惠",
        "价格",
        "付款",
        "支付",
        "售后",
        "投诉",
        "急",
        "坏",
        "收不到",
        "没收到",
        "什么时候",
        "多久",
        "地址"
    );
    private static final String REASON_SKIPPED_LOW_VALUE = "skipped_low_value";

    public EligibilityResult evaluate(ChatMessage message) {
        if (message == null) {
            return EligibilityResult.ineligible(null, "missing_message");
        }
        if (message.getDirection() != ChatMessageDirection.INBOUND) {
            return EligibilityResult.ineligible(null, "not_inbound");
        }
        if (message.getSenderRole() != ChatSenderRole.CUSTOMER) {
            return EligibilityResult.ineligible(null, "not_customer");
        }
        if (Boolean.TRUE.equals(message.getRecalled())) {
            return EligibilityResult.ineligible(null, "recalled");
        }

        String normalizedText = normalizeText(message.getTextContent());
        if (normalizedText == null) {
            return EligibilityResult.ineligible(null, "blank_text");
        }
        if (isLowValue(normalizedText)) {
            return EligibilityResult.ineligible(normalizedText, REASON_SKIPPED_LOW_VALUE);
        }
        return EligibilityResult.eligible(normalizedText);
    }

    String normalizeText(String text) {
        if (text == null || text.isBlank()) {
            return null;
        }
        String normalized = text.replaceAll("\\s+", " ").trim();
        return normalized.isBlank() ? null : normalized;
    }

    private boolean isLowValue(String normalizedText) {
        String compact = normalizedText.replace(" ", "");
        String lowerCompact = compact.toLowerCase(Locale.ROOT);
        if (LOW_VALUE_WHITELIST.contains(compact) || LOW_VALUE_WHITELIST.contains(lowerCompact)) {
            return true;
        }
        return compact.length() < 6 && LOW_VALUE_KEYWORDS.stream().noneMatch(compact::contains);
    }

    public record EligibilityResult(boolean eligible, String normalizedText, String reason) {
        static EligibilityResult eligible(String normalizedText) {
            return new EligibilityResult(true, normalizedText, null);
        }

        static EligibilityResult ineligible(String normalizedText, String reason) {
            return new EligibilityResult(false, normalizedText, reason);
        }
    }
}
