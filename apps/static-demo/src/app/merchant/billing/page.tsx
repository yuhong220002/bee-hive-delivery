"use client";

import { Progress, Tag } from "antd";

import { DataTable } from "@/components/tables/DataTable";
import { PageContainer } from "@/components/layouts/PageContainer";
import { billingStatus, billingList } from "@/mock";

export default function MerchantBillingPage() {
  return (
    <PageContainer
      title="账户与费用"
      description="展示订阅周期、Token 额度与账单清单，便于商户自助管理。"
    >
      <div className="grid gap-4 lg:grid-cols-3">
        <div className="glass-card p-5">
          <div className="text-sm text-[var(--tech-muted)]">当前订阅</div>
          <div className="mt-2 text-2xl font-semibold text-white">
            {billingStatus.plan}
          </div>
          <div className="mt-2 text-xs text-[var(--tech-muted)]">
            {billingStatus.period}
          </div>
        </div>
        <div className="glass-card p-5">
          <div className="text-sm text-[var(--tech-muted)]">Token 使用率</div>
          <Progress
            percent={billingStatus.usage}
            strokeColor="#00ffff"
            railColor="#1e1e1e"
          />
          <div className="mt-2 text-xs text-[var(--tech-muted)]">
            剩余 {billingStatus.tokensLeft}
          </div>
        </div>
        <div className="glass-card p-5">
          <div className="text-sm text-[var(--tech-muted)]">安全管理</div>
          <div className="mt-3 flex flex-col gap-2 text-sm text-white">
            <span>手机号验证：已绑定</span>
            <span>登录保护：开启</span>
          </div>
          <Tag color="cyan" className="mt-3">
            安全等级 A
          </Tag>
        </div>
      </div>
      <DataTable
        title="账单列表"
        placeholder="搜索月份"
        columns={[
          { title: "月份", dataIndex: "month", key: "month" },
          { title: "费用", dataIndex: "amount", key: "amount" },
          {
            title: "状态",
            dataIndex: "status",
            key: "status",
            render: (value) => <Tag color="cyan">{value}</Tag>,
          },
        ]}
        dataSource={billingList}
      />
    </PageContainer>
  );
}
