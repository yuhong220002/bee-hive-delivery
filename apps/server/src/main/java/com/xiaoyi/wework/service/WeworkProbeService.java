package com.xiaoyi.wework.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiaoyi.wework.dto.WeworkProbeResultResponse;
import jakarta.inject.Singleton;
import lombok.RequiredArgsConstructor;
import me.chanjar.weixin.common.error.WxErrorException;
import me.chanjar.weixin.cp.api.WxCpService;
import me.chanjar.weixin.cp.bean.external.WxCpUserExternalGroupChatInfo;
import me.chanjar.weixin.cp.bean.external.WxCpUserExternalGroupChatList;
import me.chanjar.weixin.cp.bean.external.WxCpUserExternalTagGroupList;
import me.chanjar.weixin.cp.bean.external.contact.WxCpExternalContactInfo;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@Singleton
@RequiredArgsConstructor
public class WeworkProbeService {
    private final TenantAwareWxCpServiceFactory wxCpServiceFactory;
    private final ObjectMapper objectMapper;

    public WeworkProbeResultResponse probeAccessToken(String tenantId) {
        return execute("access-token", "wework.getAccessToken", Map.of(), () -> Map.of(
            "access_token", maskToken(wxCpServiceFactory.getWxCpService(tenantId).getAccessToken())
        ), tenantId);
    }

    public WeworkProbeResultResponse probeTagGroups(String tenantId) {
        return execute("tag-groups", "externalcontact.getCorpTagList", Map.of(), () -> {
            WxCpUserExternalTagGroupList result = wxCpServiceFactory.getWxCpService(tenantId)
                .getExternalContactService()
                .getCorpTagList(null, null);
            return result;
        }, tenantId);
    }

    public WeworkProbeResultResponse probeGroupList(String tenantId, Integer limit, Integer offset) {
        Map<String, Object> request = new LinkedHashMap<>();
        request.put("limit", limit == null ? 100 : limit);
        request.put("offset", offset == null ? 0 : offset);
        return execute("group-list", "externalcontact.listGroupChat", request, () -> {
            WxCpUserExternalGroupChatList result = wxCpServiceFactory.getWxCpService(tenantId)
                .getExternalContactService()
                .listGroupChat((Integer) request.get("limit"), null, (Integer) request.get("offset"), new String[]{});
            return result;
        }, tenantId);
    }

    public WeworkProbeResultResponse probeGroupDetail(String tenantId, String chatId, Integer needName) {
        Map<String, Object> request = new LinkedHashMap<>();
        request.put("chat_id", chatId);
        request.put("need_name", needName == null ? 1 : needName);
        return execute("group-detail", "externalcontact.getGroupChat", request, () -> {
            WxCpUserExternalGroupChatInfo result = wxCpServiceFactory.getWxCpService(tenantId)
                .getExternalContactService()
                .getGroupChat(chatId, (Integer) request.get("need_name"));
            return result;
        }, tenantId);
    }

    public WeworkProbeResultResponse probeExternalContactList(String tenantId, String userId) {
        Map<String, Object> request = Map.of("user_id", userId);
        return execute("external-contact-list", "externalcontact.listExternalContacts", request, () -> {
            List<String> result = wxCpServiceFactory.getWxCpService(tenantId)
                .getExternalContactService()
                .listExternalContacts(userId);
            return Map.of("external_user_ids", result);
        }, tenantId);
    }

    public WeworkProbeResultResponse probeExternalContactDetail(String tenantId, String externalUserId) {
        Map<String, Object> request = Map.of("external_user_id", externalUserId);
        return execute("external-contact-detail", "externalcontact.getContactDetail", request, () -> {
            WxCpExternalContactInfo result = wxCpServiceFactory.getWxCpService(tenantId)
                .getExternalContactService()
                .getContactDetail(externalUserId, null);
            return result;
        }, tenantId);
    }

    public WeworkProbeResultResponse probeExternalContactChain(String tenantId) {
        return execute("external-contact-chain", "wework.externalcontact.chain", Map.of(), () -> {
            WxCpService service = wxCpServiceFactory.getWxCpService(tenantId);
            WxCpUserExternalGroupChatList groupList = service.getExternalContactService().listGroupChat(100, null, 0, new String[]{});
            String chatId = groupList.getGroupChatList().stream()
                .map(WxCpUserExternalGroupChatList.ChatStatus::getChatId)
                .filter(Objects::nonNull)
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("No group chat found"));

            WxCpUserExternalGroupChatInfo groupInfo = service.getExternalContactService().getGroupChat(chatId, 1);
            String owner = groupInfo.getGroupChat().getOwner();
            List<String> externalUserIds = service.getExternalContactService().listExternalContacts(owner);
            String externalUserId = externalUserIds.stream().findFirst()
                .orElseThrow(() -> new IllegalStateException("No external contact found for owner " + owner));
            WxCpExternalContactInfo detail = service.getExternalContactService().getContactDetail(externalUserId, null);

            Map<String, Object> result = new LinkedHashMap<>();
            result.put("chat_id", chatId);
            result.put("owner", owner);
            result.put("external_user_ids", externalUserIds);
            result.put("first_detail", detail);
            return result;
        }, tenantId);
    }

    private WeworkProbeResultResponse execute(
        String category,
        String apiName,
        Map<String, Object> requestParams,
        ThrowingSupplier<Object> supplier,
        String tenantId
    ) {
        try {
            Object response = supplier.get();
            return new WeworkProbeResultResponse(
                category,
                apiName,
                requestParams,
                true,
                "ok",
                objectMapper.writerWithDefaultPrettyPrinter().writeValueAsString(response)
            );
        } catch (WxErrorException e) {
            return new WeworkProbeResultResponse(category, apiName, requestParams, false,
                "wework api error: code=" + e.getError().getErrorCode() + ", message=" + e.getError().getErrorMsg(), null);
        } catch (Exception e) {
            return new WeworkProbeResultResponse(category, apiName, requestParams, false, e.getMessage(), null);
        }
    }

    private String maskToken(String token) {
        if (token == null || token.isBlank()) {
            return token;
        }
        if (token.length() <= 8) {
            return "****";
        }
        return token.substring(0, 4) + "***" + token.substring(token.length() - 4);
    }

    @FunctionalInterface
    private interface ThrowingSupplier<T> {
        T get() throws Exception;
    }
}
