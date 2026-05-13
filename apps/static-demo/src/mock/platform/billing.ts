import type { TrendPoint } from "@/components/charts/TrendChart";

export const incomeTrend: TrendPoint[] = [
  { label: "11月", value: 320 },
  { label: "12月", value: 380 },
  { label: "1月", value: 420 },
];

export const costAlerts = [
  {
    key: "alert-1",
    model: "GPT-4",
    usage: "82%",
    status: "预警",
  },
  {
    key: "alert-2",
    model: "Qwen-Plus",
    usage: "56%",
    status: "正常",
  },
];
