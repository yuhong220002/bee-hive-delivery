"use client";

import {
  ApartmentOutlined,
  TeamOutlined,
  SafetyCertificateOutlined,
  LineChartOutlined,
  SettingOutlined,
} from "@ant-design/icons";

import { Header } from "@/components/layouts/Header";
import { Sidebar, type NavItem } from "@/components/layouts/Sidebar";

const platformNav: NavItem[] = [
  { key: "dashboard", label: "平台看板", href: "/platform-lite", icon: <ApartmentOutlined /> },
  { key: "tenants", label: "租户管理", href: "/platform-lite/tenants", icon: <TeamOutlined /> },
  { key: "rbac", label: "权限管理", href: "/platform-lite/rbac", icon: <SafetyCertificateOutlined /> },
  { key: "billing", label: "账务监控", href: "/platform-lite/billing", icon: <LineChartOutlined /> },
  { key: "system", label: "系统参数", href: "/platform-lite/system", icon: <SettingOutlined /> },
];

export default function PlatformLiteLayout({ children }: { children: React.ReactNode }) {
  return (
    <div className="flex min-h-screen">
      <Sidebar title="平台展示" items={platformNav} />
      <div className="flex flex-1 flex-col">
        <Header title="平台展示 Demo" subtitle="Platform Lite" />
        {children}
      </div>
    </div>
  );
}
