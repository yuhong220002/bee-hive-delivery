"use client";

import { Tag } from "antd";

import { TabsPanel } from "@/components/tabs/TabsPanel";
import { DataTable } from "@/components/tables/DataTable";
import { PageContainer } from "@/components/layouts/PageContainer";
import { accountList, permissionTree, roleList } from "@/mock";

export default function PlatformRbacPage() {
  return (
    <PageContainer
      title="权限管理"
      description="平台角色与账号分层管理，支持权限树与账号状态展示。"
    >
      <TabsPanel
        tabs={[
          {
            key: "roles",
            label: "角色管理",
            content: (
              <div className="flex flex-col gap-6">
                <DataTable
                  title="角色列表"
                  placeholder="搜索角色"
                  columns={[
                    { title: "角色", dataIndex: "role", key: "role" },
                    { title: "权限范围", dataIndex: "scope", key: "scope" },
                  ]}
                  dataSource={roleList}
                />
                <div className="glass-card p-5">
                  <div className="mb-3 text-base font-semibold text-white">
                    权限树
                  </div>
                  <div className="grid gap-4 md:grid-cols-3">
                    {permissionTree.map((node) => (
                      <div
                        key={node.title}
                        className="rounded-xl border border-white/10 bg-black/40 p-4"
                      >
                        <div className="text-sm font-semibold text-white">
                          {node.title}
                        </div>
                        <div className="mt-2 flex flex-wrap gap-2">
                          {node.children.map((item) => (
                            <Tag color="cyan" key={item}>
                              {item}
                            </Tag>
                          ))}
                        </div>
                      </div>
                    ))}
                  </div>
                </div>
              </div>
            ),
          },
          {
            key: "accounts",
            label: "账号管理",
            content: (
              <DataTable
                title="账号列表"
                placeholder="搜索账号/手机号"
                columns={[
                  { title: "账号", dataIndex: "name", key: "name" },
                  { title: "手机", dataIndex: "phone", key: "phone" },
                  { title: "邮箱", dataIndex: "email", key: "email" },
                  { title: "有效期", dataIndex: "expiredAt", key: "expiredAt" },
                  {
                    title: "状态",
                    dataIndex: "status",
                    key: "status",
                    render: (value) => (
                      <Tag
                        color={
                          value === "已订阅"
                            ? "cyan"
                            : value === "认证中"
                            ? "gold"
                            : "magenta"
                        }
                      >
                        {value}
                      </Tag>
                    ),
                  },
                ]}
                dataSource={accountList}
              />
            ),
          },
        ]}
      />
    </PageContainer>
  );
}
