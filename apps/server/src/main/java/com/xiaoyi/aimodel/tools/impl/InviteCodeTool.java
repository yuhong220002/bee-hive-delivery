package com.xiaoyi.aimodel.tools.impl;

import com.xiaoyi.aimodel.tools.ToolImplementation;
import com.xiaoyi.aimodel.tools.ToolPromptInstructionProvider;
import com.xiaoyi.site.dto.IssueRegistrationInviteCommand;
import com.xiaoyi.site.entity.RegistrationInvite;
import com.xiaoyi.site.service.RegistrationInviteService;
import dev.langchain4j.agent.tool.Tool;
import jakarta.inject.Singleton;
import lombok.RequiredArgsConstructor;

import java.time.format.DateTimeFormatter;

@Singleton
@RequiredArgsConstructor
@ToolImplementation("generate_invite_code")
public class InviteCodeTool implements ToolPromptInstructionProvider {

    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final String MISSING_INVITE_ANCHOR_MESSAGE = "当前会话未识别到可用的邀请锚点，暂时无法生成专属邀请码。";
    private static final String PROMPT_INSTRUCTION = """
        <TOOL name="generate_invite_code">
        <DESCRIPTION>生成或重新生成客户邀请码</DESCRIPTION>
        <TRIGGER>
        用户表达注册、获取邀请码、注册码、激活账号、重新生成邀请码等意图时触发。
        </TRIGGER>
        <EXECUTION>
        1. 调用 generate_invite_code 工具获取结果。
        2. 成功时：回复邀请码 + 有效期。
        3. 失败时：说明失败原因 + 建议联系客服。
        </EXECUTION>
        <FORBIDDEN>
        - 不得复用对话历史中的任何邀请码。
        - 不得罗列、对比、推荐旧邀请码。
        - 不得在未调用工具的情况下输出任何邀请码。
        - 如果用户要求重新生成，也只能转述本轮工具返回结果。
        </FORBIDDEN>
        </TOOL>
        """;

    private final RegistrationInviteService registrationInviteService;

    @Override
    public String promptInstruction() {
        return PROMPT_INSTRUCTION;
    }

    public Object createRuntimeTool(String sourceType, String sourceConfigId, String sourceUserId) {
        return createRuntimeTool(sourceType, sourceConfigId, sourceUserId, null);
    }

    public Object createRuntimeTool(String sourceType, String sourceConfigId, String sourceUserId, String issuerId) {
        return new RuntimeInviteCodeTool(sourceType, sourceConfigId, sourceUserId, issuerId);
    }

    private String generateInviteCode(String sourceType, String sourceConfigId, String sourceUserId, String issuerId) {
        if (sourceUserId == null || sourceUserId.isBlank()) {
            return MISSING_INVITE_ANCHOR_MESSAGE;
        }

        RegistrationInvite inviteCode = registrationInviteService.issueInvite(
            new IssueRegistrationInviteCommand(
                sourceType,
                sourceConfigId,
                sourceUserId,
                "AI_AGENT",
                issuerId
            )
        );

        String code = inviteCode.getInviteCode();
        String expiry = inviteCode.getExpiresAt() == null ? "未知" : inviteCode.getExpiresAt().format(FORMATTER);
        return "邀请码：" + code + "，有效期至：" + expiry;
    }

    private final class RuntimeInviteCodeTool {
        private final String sourceType;
        private final String sourceConfigId;
        private final String sourceUserId;
        private final String issuerId;

        private RuntimeInviteCodeTool(String sourceType, String sourceConfigId, String sourceUserId, String issuerId) {
            this.sourceType = sourceType;
            this.sourceConfigId = sourceConfigId;
            this.sourceUserId = sourceUserId;
            this.issuerId = issuerId;
        }

        @Tool("生成网站注册邀请码。当用户提到注册、邀请码、注册码、开通账号等意图时调用。仅对外部联系人生效。")
        public String generateInviteCode() {
            return InviteCodeTool.this.generateInviteCode(sourceType, sourceConfigId, sourceUserId, issuerId);
        }
    }
}
