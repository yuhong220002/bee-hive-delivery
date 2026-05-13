"use client";

import { Tag } from "antd";

import { TrendChart } from "@/components/charts/TrendChart";
import { EmptyState } from "@/components/empty-states/EmptyState";
import { DataTable } from "@/components/tables/DataTable";
import { PageContainer } from "@/components/layouts/PageContainer";
import { incomeTrend, costAlerts } from "@/mock";

export default function PlatformBillingPage() {
  return (
    <PageContainer
      title="全局账务监控"
      description="追踪平台收入与模型成本消耗，及时预警异常波动。"
    >
      <div>
        <div className="mb-3 text-sm text-[var(--tech-muted)]">收入趋势</div>
        <TrendChart data={incomeTrend} />
      </div>
      <DataTable
        title="成本预警"
        placeholder="搜索模型"
        columns={[
          { title: "模型", dataIndex: "model", key: "model" },
          { title: "消耗", dataIndex: "usage", key: "usage" },
          {
            title: "状态",
            dataIndex: "status",
            key: "status",
            render: (value) => (
              <Tag color={value === "预警" ? "magenta" : "cyan"}>{value}</Tag>
            ),
          },
        ]}
        dataSource={costAlerts}
      />
      <EmptyState
        title="暂无更多异常预警"
        description="当前模型调用成本处于安全区间。"
      />
    </PageContainer>
  );
}
