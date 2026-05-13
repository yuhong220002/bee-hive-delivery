"use client";

import { TrendChart } from "@/components/charts/TrendChart";
import { DataTable } from "@/components/tables/DataTable";
import { PageContainer } from "@/components/layouts/PageContainer";
import { analyticsSummary, revenueTrend } from "@/mock";

export default function PlatformFullAnalyticsPage() {
  return (
    <PageContainer
      title="成交与售后行情"
      description="从多维度观察平台整体成交与售后表现趋势。"
    >
      <div>
        <div className="mb-3 text-sm text-[var(--tech-muted)]">成交趋势</div>
        <TrendChart data={revenueTrend} />
      </div>
      <DataTable
        title="关键指标"
        columns={[
          { title: "维度", dataIndex: "dimension", key: "dimension" },
          { title: "数值", dataIndex: "value", key: "value" },
        ]}
        dataSource={analyticsSummary}
      />
    </PageContainer>
  );
}
