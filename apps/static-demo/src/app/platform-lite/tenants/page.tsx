"use client";

import { Tag } from "antd";

import { DataTable } from "@/components/tables/DataTable";
import { PageContainer } from "@/components/layouts/PageContainer";
import { tenantList } from "@/mock";

export default function PlatformTenantsPage() {
  return (
    <PageContainer
      title="租户生命周期管理"
      description="支持审核、启停与配额管理，确保平台资源合理分配。"
    >
      <DataTable
        title="租户列表"
        placeholder="搜索租户"
        columns={[
          { title: "商户名称", dataIndex: "name", key: "name" },
          {
            title: "状态",
            dataIndex: "status",
            key: "status",
            render: (value) => (
              <Tag color={value === "审核中" ? "gold" : "cyan"}>{value}</Tag>
            ),
          },
          { title: "机器人配额", dataIndex: "robots", key: "robots" },
          { title: "知识库存储", dataIndex: "storage", key: "storage" },
        ]}
        dataSource={tenantList}
      />
    </PageContainer>
  );
}
