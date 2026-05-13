"use client";

import { PageContainer } from "@/components/layouts/PageContainer";
import { StatCard } from "@/components/charts/StatCard";
import { TrendChart } from "@/components/charts/TrendChart";
import { platformStats, revenueTrend } from "@/mock";

export default function PlatformLiteDashboardPage() {
  return (
    <PageContainer
      title="平台数据看板"
      description="聚焦租户规模、收入趋势与模型成本，快速掌握平台运营健康度。"
    >
      <div className="grid gap-4 lg:grid-cols-4">
        {platformStats.map((stat) => (
          <StatCard key={stat.title} {...stat} />
        ))}
      </div>
      <div className="grid gap-6 lg:grid-cols-2">
        <div>
          <div className="mb-3 text-sm text-[var(--tech-muted)]">收入趋势</div>
          <TrendChart data={revenueTrend} />
        </div>
        <div className="glass-card p-5">
          <div className="mb-3 text-base font-semibold text-white">平台动态</div>
          <div className="space-y-3 text-sm text-[var(--tech-muted)]">
            <div>今日新增商户：12</div>
            <div>模型调用峰值：19:30</div>
            <div>敏感词拦截：48 条</div>
            <div>系统健康度：99.9%</div>
          </div>
        </div>
      </div>
    </PageContainer>
  );
}
