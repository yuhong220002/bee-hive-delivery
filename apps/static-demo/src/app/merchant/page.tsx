"use client";

import { PageContainer } from "@/components/layouts/PageContainer";
import { StatCard } from "@/components/charts/StatCard";
import { TrendChart } from "@/components/charts/TrendChart";
import { WordCloud } from "@/components/charts/WordCloud";
import { merchantStats, merchantTrend, hotWords } from "@/mock";

export default function MerchantDashboardPage() {
  return (
    <PageContainer
      title="商户数据看板"
      description="聚焦对话效率、转化表现与用户关注热点，帮助运营人员快速判断 AI 服务效果。"
    >
      <div className="grid gap-4 lg:grid-cols-4">
        {merchantStats.map((stat) => (
          <StatCard key={stat.title} {...stat} />
        ))}
      </div>
      <div className="grid gap-6 lg:grid-cols-2">
        <div>
          <div className="mb-3 text-sm text-[var(--tech-muted)]">对话趋势</div>
          <TrendChart data={merchantTrend} />
        </div>
        <div>
          <div className="mb-3 text-sm text-[var(--tech-muted)]">热词分析</div>
          <WordCloud words={hotWords} />
        </div>
      </div>
    </PageContainer>
  );
}
