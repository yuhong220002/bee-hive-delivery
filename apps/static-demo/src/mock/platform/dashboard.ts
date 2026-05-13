import type { TrendPoint } from "@/components/charts/TrendChart";

export const platformStats: Array<{
  title: string;
  value: string;
  trend?: { direction: "up" | "down"; value: string };
}> = [
  { title: "活跃商户", value: "268", trend: { direction: "up", value: "+8.2%" } },
  { title: "平台日收入", value: "¥126,400", trend: { direction: "up", value: "+4.8%" } },
  { title: "模型成本", value: "¥38,920", trend: { direction: "down", value: "-2.1%" } },
  { title: "违规拦截", value: "1,042", trend: { direction: "up", value: "+12.5%" } },
];

export const revenueTrend: TrendPoint[] = [
  { label: "01-22", value: 80 },
  { label: "01-23", value: 110 },
  { label: "01-24", value: 140 },
  { label: "01-25", value: 130 },
  { label: "01-26", value: 170 },
  { label: "01-27", value: 190 },
  { label: "01-28", value: 210 },
];
