import type { ConfigField } from "@/components/forms/ConfigForm";

export const wechatConfig: ConfigField[] = [
  { label: "CorpID", value: "wx_39f5a8b1" },
  { label: "AgentID", value: "100012" },
  { label: "Secret", value: "**************" },
  { label: "Token", value: "********" },
  { label: "Webhook URL", value: "https://demo.xiaoyi.ai/wecom/hook" },
  {
    label: "连接状态",
    value: true,
    type: "switch",
    status: "ok",
    statusText: "已连接",
  },
];
