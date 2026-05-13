"use client";

import {
  DatabaseOutlined,
  SettingOutlined,
  BarChartOutlined,
  CreditCardOutlined,
  MessageOutlined,
} from "@ant-design/icons";

import { Header } from "@/components/layouts/Header";
import { Sidebar, type NavItem } from "@/components/layouts/Sidebar";

const merchantNav: NavItem[] = [
  { key: "dashboard", label: "数据看板", href: "/merchant", icon: <BarChartOutlined /> },
  { key: "wechat", label: "企微绑定", href: "/merchant/wechat-binding", icon: <SettingOutlined /> },
  { key: "knowledge", label: "知识库管理", href: "/merchant/knowledge", icon: <DatabaseOutlined /> },
  { key: "conversation", label: "对话管理", href: "/merchant/conversation", icon: <MessageOutlined /> },
  { key: "billing", label: "账户与费用", href: "/merchant/billing", icon: <CreditCardOutlined /> },
];

export default function MerchantLayout({ children }: { children: React.ReactNode }) {
  return (
    <div className="flex min-h-screen">
      <Sidebar title="商户管理" items={merchantNav} />
      <div className="flex flex-1 flex-col">
        <Header title="商户端 Demo" subtitle="Merchant Console" />
        {children}
      </div>
    </div>
  );
}
