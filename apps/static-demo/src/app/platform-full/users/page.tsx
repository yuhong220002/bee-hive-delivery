"use client";

import { useMemo, useState } from "react";
import { Tag } from "antd";

import { DataTable } from "@/components/tables/DataTable";
import { MerchantSwitcher } from "@/components/merchant-switcher/MerchantSwitcher";
import { PageContainer } from "@/components/layouts/PageContainer";
import { globalUsers, merchantOptions } from "@/mock";

export default function PlatformFullUsersPage() {
  const [merchant, setMerchant] = useState("all");

  const filteredUsers = useMemo(
    () =>
      merchant === "all"
        ? globalUsers
        : globalUsers.filter((user) => user.merchant === merchant),
    [merchant],
  );

  return (
    <PageContainer
      title="全平台用户库"
      description="统一查看用户来源、商户归属与订单标签。"
    >
      <div className="flex justify-end">
        <MerchantSwitcher
          value={merchant}
          options={merchantOptions}
          onChange={setMerchant}
        />
      </div>
      <DataTable
        title="用户列表"
        placeholder="搜索用户/订单"
        columns={[
          { title: "用户", dataIndex: "name", key: "name" },
          { title: "渠道", dataIndex: "channel", key: "channel" },
          { title: "商户", dataIndex: "merchant", key: "merchant" },
          { title: "订单", dataIndex: "order", key: "order" },
          {
            title: "标签",
            dataIndex: "tags",
            key: "tags",
            render: (value: string[]) => (
              <div className="flex flex-wrap gap-1">
                {value.map((tag) => (
                  <Tag color="cyan" key={tag}>
                    {tag}
                  </Tag>
                ))}
              </div>
            ),
          },
        ]}
        dataSource={filteredUsers}
      />
    </PageContainer>
  );
}
