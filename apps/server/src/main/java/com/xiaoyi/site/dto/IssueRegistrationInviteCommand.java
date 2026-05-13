package com.xiaoyi.site.dto;

public record IssueRegistrationInviteCommand(
    String sourceType,
    String sourceConfigId,
    String sourceUserId,
    String issuerType,
    String issuerId
) {
}
