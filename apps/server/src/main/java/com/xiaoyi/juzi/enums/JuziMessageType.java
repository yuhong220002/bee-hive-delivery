package com.xiaoyi.juzi.enums;

public enum JuziMessageType {
    UNKNOWN("0", "未知"),
    FILE("1", "文件"),
    VOICE("2", "语音"),
    CARD("3", "名片"),
    CHAT_HISTORY("4", "聊天历史"),
    EMOTION("5", "表情"),
    IMAGE("6", "图片"),
    TEXT("7", "文字"),
    LOCATION("8", "位置"),
    WEAPP("9", "小程序"),
    MONEY("10", "钱相关"),
    RECALL("11", "撤回消息"),
    LINK("12", "链接消息"),
    VIDEO("13", "视频"),
    VIDEO_FEED("14", "视频号消息"),
    VOIP("15", "语音/视频通话"),
    GROUP_RELAY("16", "群聊接龙消息"),
    NOTE("17", "笔记消息"),
    GROUP_INVITE("9999", "入群邀请"),
    SYSTEM("10000", "系统消息"),
    WECHAT_SYSTEM("10001", "企业微信系统消息"),
    APP("10002", "应用类型消息");

    private final String code;
    private final String description;

    JuziMessageType(String code, String description) {
        this.code = code;
        this.description = description;
    }

    public String getCode() {
        return code;
    }

    public String getDescription() {
        return description;
    }

    public static JuziMessageType fromCode(String code) {
        if (code == null || code.isBlank()) {
            return UNKNOWN;
        }
        for (JuziMessageType type : values()) {
            if (type.code.equals(code.trim())) {
                return type;
            }
        }
        return UNKNOWN;
    }

    public boolean isSupported() {
        return this == TEXT || this == VOICE || this == IMAGE;
    }
}
