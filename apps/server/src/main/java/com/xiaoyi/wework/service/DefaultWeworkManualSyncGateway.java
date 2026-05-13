package com.xiaoyi.wework.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiaoyi.wework.entity.WeworkConfig;
import jakarta.inject.Singleton;
import lombok.RequiredArgsConstructor;
import me.chanjar.weixin.cp.api.WxCpService;
import me.chanjar.weixin.cp.api.impl.WxCpServiceImpl;
import me.chanjar.weixin.cp.bean.external.WxCpUserExternalGroupChatInfo;
import me.chanjar.weixin.cp.bean.external.WxCpUserExternalGroupChatList;
import me.chanjar.weixin.cp.bean.external.WxCpUserExternalTagGroupList;
import me.chanjar.weixin.cp.bean.external.contact.WxCpExternalContactInfo;
import me.chanjar.weixin.cp.config.impl.WxCpDefaultConfigImpl;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Singleton
@RequiredArgsConstructor
public class DefaultWeworkManualSyncGateway implements WeworkManualSyncGateway {
    private final ObjectMapper objectMapper;

    @Override
    public List<ContactPayload> fetchContacts(WeworkConfig config) {
        try {
            WxCpService service = buildService(config);
            WxCpUserExternalGroupChatList groupList = service.getExternalContactService().listGroupChat(100, null, 0, new String[]{});
            Set<String> owners = new LinkedHashSet<>();
            for (WxCpUserExternalGroupChatList.ChatStatus chatStatus : groupList.getGroupChatList()) {
                WxCpUserExternalGroupChatInfo info = service.getExternalContactService().getGroupChat(chatStatus.getChatId(), 0);
                if (info.getGroupChat() != null && info.getGroupChat().getOwner() != null) {
                    owners.add(info.getGroupChat().getOwner());
                }
            }
            List<ContactPayload> result = new ArrayList<>();
            for (String owner : owners) {
                List<String> externalUserIds = service.getExternalContactService().listExternalContacts(owner);
                for (String externalUserId : externalUserIds) {
                    WxCpExternalContactInfo detail = service.getExternalContactService().getContactDetail(externalUserId, null);
                    result.add(new ContactPayload(
                        externalUserId,
                        LocalDateTime.now(),
                        objectMapper.writeValueAsString(detail)
                    ));
                }
            }
            return result;
        } catch (Exception e) {
            throw new IllegalStateException("企微联系人同步失败: " + e.getMessage(), e);
        }
    }

    @Override
    public List<TagPayload> fetchTags(WeworkConfig config) {
        try {
            WxCpService service = buildService(config);
            WxCpUserExternalTagGroupList tagGroupList = service.getExternalContactService().getCorpTagList(null, null);
            JsonNode root = objectMapper.valueToTree(tagGroupList);
            List<TagPayload> result = new ArrayList<>();
            JsonNode groups = root.path("tagGroup");
            if (!groups.isArray()) {
                groups = root.path("tag_group");
            }
            for (JsonNode group : groups) {
                String groupId = text(group, "groupId", "group_id");
                result.add(new TagPayload("GROUP", groupId, null, group.toString()));
                JsonNode tags = group.path("tag");
                if (!tags.isArray()) {
                    tags = group.path("tags");
                }
                for (JsonNode tag : tags) {
                    result.add(new TagPayload("TAG", text(tag, "id", "tagId", "tag_id"), groupId, tag.toString()));
                }
            }
            return result;
        } catch (Exception e) {
            throw new IllegalStateException("企微标签同步失败: " + e.getMessage(), e);
        }
    }

    private WxCpService buildService(WeworkConfig config) {
        WxCpDefaultConfigImpl wxConfig = new WxCpDefaultConfigImpl();
        wxConfig.setCorpId(config.getCorpId());
        wxConfig.setAgentId(Integer.parseInt(config.getAgentId()));
        wxConfig.setCorpSecret(config.getSecret());
        WxCpService service = new WxCpServiceImpl();
        service.setWxCpConfigStorage(wxConfig);
        return service;
    }

    private String text(JsonNode node, String... fieldNames) {
        for (String fieldName : fieldNames) {
            JsonNode value = node.path(fieldName);
            if (!value.isMissingNode() && !value.isNull() && !value.asText().isBlank()) {
                return value.asText();
            }
        }
        return null;
    }
}
