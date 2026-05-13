export const merchantOptions = [
  { value: "all", label: "全部商户" },
  { value: "拾光美妆", label: "拾光美妆" },
  { value: "织梦服饰", label: "织梦服饰" },
  { value: "雾里花坊", label: "雾里花坊" },
];

export const globalProducts = [
  { key: "gp-1", name: "鎏光玻尿酸精华", merchant: "拾光美妆", category: "精华", price: "¥428" },
  { key: "gp-2", name: "云感真丝衬衫", merchant: "织梦服饰", category: "上衣", price: "¥699" },
  { key: "gp-3", name: "暮色丝绒口红礼盒", merchant: "拾光美妆", category: "彩妆", price: "¥368" },
  { key: "gp-4", name: "轻量通勤百褶半裙", merchant: "织梦服饰", category: "下装", price: "¥459" },
];

export const globalUsers = [
  {
    key: "gu-1",
    name: "王文",
    channel: "企微",
    merchant: "拾光美妆",
    order: "精华套装 x2",
    tags: ["高潜", "会员"],
  },
  {
    key: "gu-2",
    name: "周婷",
    channel: "小程序",
    merchant: "织梦服饰",
    order: "真丝衬衫 x1",
    tags: ["活跃"],
  },
  {
    key: "gu-3",
    name: "赵楠",
    channel: "官网",
    merchant: "雾里花坊",
    order: "香氛蜡烛 x3",
    tags: ["新客"],
  },
];

export const globalKnowledgeFiles = [
  {
    key: "gkf-1",
    name: "精华成分与敏感肌指南.pdf",
    type: "PDF",
    status: "已训练",
    merchant: "拾光美妆",
    updatedAt: "2026-01-29",
  },
  {
    key: "gkf-2",
    name: "春季成衣尺码表.xlsx",
    type: "Excel",
    status: "已训练",
    merchant: "织梦服饰",
    updatedAt: "2026-01-27",
  },
  {
    key: "gkf-3",
    name: "香氛产品话术手册.docx",
    type: "Word",
    status: "训练中",
    merchant: "雾里花坊",
    updatedAt: "2026-01-28",
  },
];

export const globalKnowledgeSlices = [
  {
    id: "GS-001",
    title: "敏感肌舒缓成分列表",
    source: "精华成分与敏感肌指南.pdf",
    keyword: "舒缓/敏感肌",
    priority: "高",
    status: "已上线",
    merchant: "拾光美妆",
  },
  {
    id: "GS-002",
    title: "真丝面料护理要点",
    source: "春季成衣尺码表.xlsx",
    keyword: "护理/洗涤",
    priority: "中",
    status: "已上线",
    merchant: "织梦服饰",
  },
  {
    id: "GS-003",
    title: "香氛使用场景推荐",
    source: "香氛产品话术手册.docx",
    keyword: "氛围/送礼",
    priority: "中",
    status: "待审核",
    merchant: "雾里花坊",
  },
];

export const globalProductCatalog = [
  {
    key: "gp-c-1",
    name: "鎏光玻尿酸精华",
    category: "精华",
    price: "¥428",
    stock: 96,
    status: "在售",
    merchant: "拾光美妆",
  },
  {
    key: "gp-c-2",
    name: "云感真丝衬衫",
    category: "上衣",
    price: "¥699",
    stock: 56,
    status: "在售",
    merchant: "织梦服饰",
  },
  {
    key: "gp-c-3",
    name: "晨雾香氛蜡烛",
    category: "家居香氛",
    price: "¥288",
    stock: 120,
    status: "主推",
    merchant: "雾里花坊",
  },
];

type SessionStatus = "已解决" | "转人工" | "进行中";

export const globalChatSessions: Array<{
  id: string;
  user: string;
  title: string;
  preview: string;
  time: string;
  status: SessionStatus;
  unread?: number;
  merchant: string;
}> = [
  {
    id: "p-001",
    user: "林小姐",
    title: "精华适用肤质咨询",
    preview: "敏感肌能用吗？",
    time: "10:24",
    status: "已解决",
    unread: 0,
    merchant: "拾光美妆",
  },
  {
    id: "p-002",
    user: "周先生",
    title: "衬衫尺码建议",
    preview: "175身高选哪个码？",
    time: "09:58",
    status: "进行中",
    unread: 2,
    merchant: "织梦服饰",
  },
  {
    id: "p-003",
    user: "陈女士",
    title: "香氛礼盒送礼场景",
    preview: "想要低饱和香调",
    time: "昨天",
    status: "转人工",
    unread: 1,
    merchant: "雾里花坊",
  },
];

export const globalChatMessages: Record<
  string,
  Array<{ id: string; role: "user" | "assistant"; content: string; time: string }>
> = {
  "p-001": [
    {
      id: "p-001-1",
      role: "user",
      content: "敏感肌可以用这款精华吗？",
      time: "10:20",
    },
    {
      id: "p-001-2",
      role: "assistant",
      content: "可以的，成分以舒缓修护为主，建议先局部试用。",
      time: "10:21",
    },
  ],
  "p-002": [
    {
      id: "p-002-1",
      role: "user",
      content: "身高175体重68，选M还是L？",
      time: "09:55",
    },
    {
      id: "p-002-2",
      role: "assistant",
      content: "建议选L，更舒适也更符合通勤宽松感。",
      time: "09:56",
    },
  ],
  "p-003": [
    {
      id: "p-003-1",
      role: "user",
      content: "想要低饱和香调，推荐哪款？",
      time: "昨天 19:12",
    },
    {
      id: "p-003-2",
      role: "assistant",
      content: "推荐晨雾香氛蜡烛，柑橘+木质调很温柔。",
      time: "昨天 19:13",
    },
  ],
};

export const analyticsSummary = [
  { key: "ga-1", dimension: "成交金额", value: "¥1,280万" },
  { key: "ga-2", dimension: "售后工单", value: "3,480" },
  { key: "ga-3", dimension: "退货率", value: "3.2%" },
];
