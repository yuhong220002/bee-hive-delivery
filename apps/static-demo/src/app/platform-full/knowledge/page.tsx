"use client";

import { useMemo, useState } from "react";
import { Tag } from "antd";

import { TabsPanel } from "@/components/tabs/TabsPanel";
import { DataTable } from "@/components/tables/DataTable";
import { MerchantSwitcher } from "@/components/merchant-switcher/MerchantSwitcher";
import { PageContainer } from "@/components/layouts/PageContainer";
import {
  globalKnowledgeFiles,
  globalKnowledgeSlices,
  globalProductCatalog,
  merchantOptions,
} from "@/mock";

export default function PlatformFullKnowledgePage() {
  const [merchant, setMerchant] = useState("all");

  const filteredFiles = useMemo(
    () =>
      merchant === "all"
        ? globalKnowledgeFiles
        : globalKnowledgeFiles.filter((item) => item.merchant === merchant),
    [merchant],
  );
  const filteredSlices = useMemo(
    () =>
      merchant === "all"
        ? globalKnowledgeSlices
        : globalKnowledgeSlices.filter((item) => item.merchant === merchant),
    [merchant],
  );
  const filteredProducts = useMemo(
    () =>
      merchant === "all"
        ? globalProductCatalog
        : globalProductCatalog.filter((item) => item.merchant === merchant),
    [merchant],
  );

  return (
    <PageContainer
      title="全平台知识库"
      description="复用商户端知识库能力，支持商户筛选与统一治理。"
    >
      <TabsPanel
        extra={
          <MerchantSwitcher
            value={merchant}
            options={merchantOptions}
            onChange={setMerchant}
          />
        }
        tabs={[
          {
            key: "files",
            label: "文件管理",
            content: (
              <DataTable
                title="文件列表"
                placeholder="搜索文件/商户"
                columns={[
                  { title: "文件名称", dataIndex: "name", key: "name" },
                  { title: "类型", dataIndex: "type", key: "type" },
                  {
                    title: "状态",
                    dataIndex: "status",
                    key: "status",
                    render: (value) => <Tag color="cyan">{value}</Tag>,
                  },
                  { title: "商户", dataIndex: "merchant", key: "merchant" },
                  { title: "更新时间", dataIndex: "updatedAt", key: "updatedAt" },
                ]}
                dataSource={filteredFiles}
              />
            ),
          },
          {
            key: "slices",
            label: "切片预览",
            content: (
              <DataTable
                title="切片预览"
                placeholder="搜索切片/关键词"
                columns={[
                  { title: "切片标题", dataIndex: "title", key: "title" },
                  { title: "来源", dataIndex: "source", key: "source" },
                  { title: "关键词", dataIndex: "keyword", key: "keyword" },
                  {
                    title: "优先级",
                    dataIndex: "priority",
                    key: "priority",
                    render: (value) => (
                      <Tag color={value === "高" ? "magenta" : "blue"}>
                        {value}
                      </Tag>
                    ),
                  },
                  {
                    title: "状态",
                    dataIndex: "status",
                    key: "status",
                    render: (value) => <Tag color="cyan">{value}</Tag>,
                  },
                ]}
                dataSource={filteredSlices}
              />
            ),
          },
          {
            key: "products",
            label: "商品库",
            content: (
              <DataTable
                title="商品库管理"
                placeholder="搜索商品/品类"
                columns={[
                  { title: "商品名称", dataIndex: "name", key: "name" },
                  { title: "品类", dataIndex: "category", key: "category" },
                  { title: "价格", dataIndex: "price", key: "price" },
                  { title: "库存", dataIndex: "stock", key: "stock" },
                  {
                    title: "状态",
                    dataIndex: "status",
                    key: "status",
                    render: (value) => <Tag color="cyan">{value}</Tag>,
                  },
                  { title: "商户", dataIndex: "merchant", key: "merchant" },
                ]}
                dataSource={filteredProducts}
              />
            ),
          },
        ]}
      />
    </PageContainer>
  );
}
