import type { WordItem } from "@/components/charts/WordCloud";
import type { TrendPoint } from "@/components/charts/TrendChart";

export const merchantStats: Array<{
  title: string;
  value: string;
  trend?: { direction: "up" | "down"; value: string };
}> = [
  { title: "对话总量", value: "12,560", trend: { direction: "up", value: "+12.4%" } },
  { title: "AI 解决率", value: "82%", trend: { direction: "up", value: "+3.2%" } },
  { title: "转人工率", value: "11%", trend: { direction: "down", value: "-1.6%" } },
  { title: "高意向用户", value: "1,248", trend: { direction: "up", value: "+6.1%" } },
];

export const hotWords: WordItem[] = [
  { text: "价格", weight: 8 },
  { text: "优惠券", weight: 6 },
  { text: "物流", weight: 7 },
  { text: "售后", weight: 5 },
  { text: "试用", weight: 4 },
  { text: "保修", weight: 5 },
  { text: "活动", weight: 6 },
  { text: "新品", weight: 4 },
  { text: "积分", weight: 3 },
  { text: "发票", weight: 3 },
];

export const merchantTrend: TrendPoint[] = [
  { label: "周一", value: 120 },
  { label: "周二", value: 150 },
  { label: "周三", value: 180 },
  { label: "周四", value: 160 },
  { label: "周五", value: 210 },
  { label: "周六", value: 230 },
  { label: "周日", value: 190 },
];
