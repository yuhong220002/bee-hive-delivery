import type { ConfigField } from "@/components/forms/ConfigForm";

export const systemConfig: ConfigField[] = [
  { label: "默认模型", value: "GPT-4", type: "select", options: ["GPT-4", "Gemini", "Qwen", "GLM"] },
  { label: "敏感词库版本", value: "2026-01-28" },
  { label: "合规模式", value: true, type: "switch", status: "ok", statusText: "开启" },
  { label: "高风险内容拦截", value: true, type: "switch", status: "warn", statusText: "严格" },
];

export const sensitiveWords = [
  { key: "s-1", word: "虚假宣传", level: "高" },
  { key: "s-2", word: "违规承诺", level: "中" },
  { key: "s-3", word: "诱导交易", level: "中" },
];
