"use client";

import {
  ApartmentOutlined,
  TeamOutlined,
  SafetyCertificateOutlined,
  LineChartOutlined,
  SettingOutlined,
  ShoppingOutlined,
  UserOutlined,
  MessageOutlined,
  DatabaseOutlined,
  BarChartOutlined,
} from "@ant-design/icons";

import { Header } from "@/components/layouts/Header";
import { Sidebar, type NavItem } from "@/components/layouts/Sidebar";

const platformNav: NavItem[] = [
  { key: "dashboard", label: "平台看板", href: "/platform-full", icon: <ApartmentOutlined /> },
  { key: "tenants", label: "租户管理", href: "/platform-full/tenants", icon: <TeamOutlined /> },
  { key: "rbac", label: "权限管理", href: "/platform-full/rbac", icon: <SafetyCertificateOutlined /> },
  { key: "billing", label: "账务监控", href: "/platform-full/billing", icon: <LineChartOutlined /> },
  { key: "system", label: "系统参数", href: "/platform-full/system", icon: <SettingOutlined /> },
  { key: "products", label: "全平台商品库", href: "/platform-full/products", icon: <ShoppingOutlined /> },
  { key: "users", label: "全平台用户库", href: "/platform-full/users", icon: <UserOutlined /> },
  { key: "conversations", label: "全平台对话库", href: "/platform-full/conversations", icon: <MessageOutlined /> },
  { key: "knowledge", label: "全平台知识库", href: "/platform-full/knowledge", icon: <DatabaseOutlined /> },
  { key: "analytics", label: "成交/售后行情", href: "/platform-full/analytics", icon: <BarChartOutlined /> },
];

export default function PlatformFullLayout({ children }: { children: React.ReactNode }) {
  return (
    <div className="flex min-h-screen">
      <Sidebar title="平台完整版" items={platformNav} />
      <div className="flex flex-1 flex-col">
        <Header title="平台完整版 Demo" subtitle="Platform Full" />
        {children}
      </div>
    </div>
  );
}
