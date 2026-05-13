"use client";

import { Tag } from "antd";

import { ConfigForm } from "@/components/forms/ConfigForm";
import { DataTable } from "@/components/tables/DataTable";
import { PageContainer } from "@/components/layouts/PageContainer";
import { systemConfig, sensitiveWords } from "@/mock";

export default function PlatformSystemPage() {
  return (
    <PageContainer
      title="系统参数与模型底座"
      description="支持模型版本切换、敏感词库管理与合规策略配置。"
    >
      <ConfigForm title="模型与合规配置" fields={systemConfig} />
      <DataTable
        title="平台敏感词库"
        placeholder="搜索敏感词"
        columns={[
          { title: "敏感词", dataIndex: "word", key: "word" },
          {
            title: "等级",
            dataIndex: "level",
            key: "level",
            render: (value) => <Tag color="magenta">{value}</Tag>,
          },
        ]}
        dataSource={sensitiveWords}
      />
    </PageContainer>
  );
}
