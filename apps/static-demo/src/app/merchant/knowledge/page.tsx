"use client";

import { Tag } from "antd";

import { TabsPanel } from "@/components/tabs/TabsPanel";
import { DataTable } from "@/components/tables/DataTable";
import { PageContainer } from "@/components/layouts/PageContainer";
import { knowledgeFiles, knowledgeSlices, productList } from "@/mock";

export default function MerchantKnowledgePage() {
  return (
    <PageContainer
      title="知识库管理"
      description="统一管理文件、切片与商品知识，支持检索与训练状态追踪。"
    >
      <TabsPanel
        tabs={[
          {
            key: "files",
            label: "文件管理",
            content: (
              <DataTable
                title="文件列表"
                placeholder="搜索文件/负责人"
                columns={[
                  { title: "文件名称", dataIndex: "name", key: "name" },
                  { title: "类型", dataIndex: "type", key: "type" },
                  {
                    title: "状态",
                    dataIndex: "status",
                    key: "status",
                    render: (value) => <Tag color="cyan">{value}</Tag>,
                  },
                  { title: "负责人", dataIndex: "owner", key: "owner" },
                  { title: "更新时间", dataIndex: "updatedAt", key: "updatedAt" },
                ]}
                dataSource={knowledgeFiles}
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
                dataSource={knowledgeSlices}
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
                    title: "标签",
                    dataIndex: "tag",
                    key: "tag",
                    render: (value) => <Tag color="cyan">{value}</Tag>,
                  },
                ]}
                dataSource={productList}
              />
            ),
          },
        ]}
      />
    </PageContainer>
  );
}
