"use client";

import { DataTable } from "@/components/tables/DataTable";
import { PageContainer } from "@/components/layouts/PageContainer";
import { globalProducts } from "@/mock";

export default function PlatformFullProductsPage() {
  return (
    <PageContainer
      title="全平台商品库"
      description="按商户维度汇总商品信息，支持统一筛选与查看。"
    >
      <DataTable
        title="商品列表"
        placeholder="搜索商品/商户"
        columns={[
          { title: "商品", dataIndex: "name", key: "name" },
          { title: "商户", dataIndex: "merchant", key: "merchant" },
          { title: "品类", dataIndex: "category", key: "category" },
          { title: "价格", dataIndex: "price", key: "price" },
        ]}
        dataSource={globalProducts}
      />
    </PageContainer>
  );
}
