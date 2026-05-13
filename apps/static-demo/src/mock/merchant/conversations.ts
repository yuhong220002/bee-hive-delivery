type SessionStatus = "已解决" | "转人工" | "进行中";

export const chatSessions: Array<{
  id: string;
  user: string;
  title: string;
  preview: string;
  time: string;
  status: SessionStatus;
  unread?: number;
}> = [
  {
    id: "m-001",
    user: "林小姐",
    title: "询问鎏光精华适用肤质",
    preview: "我皮肤偏敏感，这款精华可以用吗？",
    time: "10:24",
    status: "已解决",
    unread: 0,
  },
  {
    id: "m-002",
    user: "周先生",
    title: "真丝衬衫尺码咨询",
    preview: "身高175穿M会不会偏紧？",
    time: "09:58",
    status: "进行中",
    unread: 2,
  },
  {
    id: "m-003",
    user: "陈女士",
    title: "口红礼盒送礼场景",
    preview: "想要日常通勤的色号推荐",
    time: "昨天",
    status: "转人工",
    unread: 1,
  },
  {
    id: "m-004",
    user: "夏先生",
    title: "羊毛大衣退换货政策",
    preview: "尺码不合适能换吗？",
    time: "昨天",
    status: "已解决",
    unread: 0,
  },
];

export const chatMessages: Record<string, Array<{ id: string; role: "user" | "assistant"; content: string; time: string }>> =
  {
    "m-001": [
      {
        id: "m-001-1",
        role: "user",
        content: "我皮肤偏敏感，这款鎏光精华能用吗？",
        time: "10:20",
      },
      {
        id: "m-001-2",
        role: "assistant",
        content:
          "可以的，它主打舒缓与修护，建议先在耳后试用，确认无刺激后再全脸使用。",
        time: "10:21",
      },
      {
        id: "m-001-3",
        role: "user",
        content: "那搭配面霜有什么推荐吗？",
        time: "10:22",
      },
      {
        id: "m-001-4",
        role: "assistant",
        content: "推荐同系列的轻润修护面霜，帮助锁水并增强屏障。",
        time: "10:23",
      },
    ],
    "m-002": [
      {
        id: "m-002-1",
        role: "user",
        content: "身高175穿M会不会偏紧？",
        time: "09:55",
      },
      {
        id: "m-002-2",
        role: "assistant",
        content:
          "这款真丝衬衫版型偏修身，若喜欢宽松建议选L，我可以给你参考尺码表。",
        time: "09:56",
      },
    ],
    "m-003": [
      {
        id: "m-003-1",
        role: "user",
        content: "送朋友想要通勤色号，推荐哪支？",
        time: "昨天 19:10",
      },
      {
        id: "m-003-2",
        role: "assistant",
        content: "推荐#302豆沙玫瑰，显气色且不挑肤色。",
        time: "昨天 19:12",
      },
    ],
    "m-004": [
      {
        id: "m-004-1",
        role: "user",
        content: "大衣尺码不合适可以换吗？",
        time: "昨天 18:02",
      },
      {
        id: "m-004-2",
        role: "assistant",
        content:
          "支持7天内换货，请保持吊牌与包装完整，我可以帮你提交换货申请。",
        time: "昨天 18:04",
      },
    ],
  };

type AssistantField = {
  label: string;
  value: string | boolean;
  type?: "text" | "select" | "switch";
  options?: string[];
  status?: "ok" | "warn" | "error";
  statusText?: string;
};

export const assistantSettings: AssistantField[] = [
  { label: "转人工阈值（分钟）", value: "5", type: "text" },
  {
    label: "高敏感词拦截",
    value: true,
    type: "switch",
    status: "ok",
    statusText: "已启用",
  },
  {
    label: "话术风格",
    value: "温柔细致",
    type: "select",
    options: ["温柔细致", "专业理性", "时尚活力"],
  },
];

export const assistantSkills = [
  "售前引导",
  "售后关怀",
  "会员升级",
  "尺码推荐",
  "成分解读",
];

export const presetSkillPacks = [
  { key: "sp-1", name: "售前体验包", desc: "上新推荐、试色引导、优惠券触达" },
  { key: "sp-2", name: "售后服务包", desc: "换货流程、物流跟踪、补偿建议" },
];
