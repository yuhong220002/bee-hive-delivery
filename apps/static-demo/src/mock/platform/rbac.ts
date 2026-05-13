export const roleList = [
  { key: "r-1", role: "平台管理员", scope: "系统全局" },
  { key: "r-2", role: "客服主管", scope: "对话与知识库" },
  { key: "r-3", role: "运营专员", scope: "活动与内容" },
  { key: "r-4", role: "财务主管", scope: "账务监控" },
];

export const permissionTree = [
  {
    title: "租户管理",
    children: ["审核", "启停", "配额"],
  },
  {
    title: "账务监控",
    children: ["收入统计", "成本预警"],
  },
  {
    title: "系统参数",
    children: ["模型切换", "敏感词库"],
  },
];

export const accountList = [
  {
    key: "a-1",
    name: "刘然",
    phone: "138-2288-0923",
    email: "liuran@xiaoyi.ai",
    expiredAt: "2026-12-31",
    status: "已订阅",
  },
  {
    key: "a-2",
    name: "周宁",
    phone: "186-5591-7421",
    email: "zhouning@xiaoyi.ai",
    expiredAt: "2026-06-30",
    status: "认证中",
  },
  {
    key: "a-3",
    name: "韩雪",
    phone: "177-3012-8840",
    email: "hanxue@xiaoyi.ai",
    expiredAt: "2026-01-15",
    status: "过期",
  },
];
