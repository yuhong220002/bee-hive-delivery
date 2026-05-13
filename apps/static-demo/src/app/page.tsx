"use client";

import Link from "next/link";
import { Button } from "antd";
import {
  ApartmentOutlined,
  AppstoreOutlined,
  RocketOutlined,
} from "@ant-design/icons";

const options = [
  {
    title: "商户端 Demo",
    desc: "运营商户视角，包含企微绑定、知识库管理、对话管理与账务。",
    href: "/merchant",
    icon: <AppstoreOutlined />,
    badge: "Merchant",
  },
  {
    title: "平台展示 Demo",
    desc: "平台管理员视角，聚焦租户、权限、账务与系统参数。",
    href: "/platform-lite",
    icon: <ApartmentOutlined />,
    badge: "Platform Lite",
  },
  {
    title: "平台完整 Demo",
    desc: "超级管理员视角，扩展全平台商品、用户、对话与知识库。",
    href: "/platform-full",
    icon: <RocketOutlined />,
    badge: "Platform Full",
  },
];

export default function HomePage() {
  return (
    <main className="min-h-screen px-6 py-12">
      <div className="mx-auto max-w-6xl">
        <div className="mb-10 flex flex-col gap-3">
          <span className="badge-pill">Tech Innovation Theme</span>
          <h1 className="text-4xl font-semibold tracking-tight">
            XiaoYi 静态 Demo 展示中心
          </h1>
          <p className="max-w-2xl text-sm text-[var(--tech-muted)]">
            选择要进入的系统版本，所有数据为 Mock，不涉及真实接口或鉴权。
          </p>
        </div>
        <div className="grid gap-6 md:grid-cols-3">
          {options.map((item) => (
            <Link
              key={item.href}
              href={item.href}
              className="gradient-border block"
            >
              <div className="glass-card flex h-full flex-col gap-4 p-6">
                <div className="flex items-center justify-between">
                  <div className="text-2xl text-[var(--tech-primary)]">
                    {item.icon}
                  </div>
                  <span className="badge-pill">{item.badge}</span>
                </div>
                <div>
                  <h2 className="text-xl font-semibold">{item.title}</h2>
                  <p className="mt-2 text-sm text-[var(--tech-muted)]">
                    {item.desc}
                  </p>
                </div>
                <Button
                  type="primary"
                  size="large"
                  className="mt-auto"
                >
                  进入系统
                </Button>
              </div>
            </Link>
          ))}
        </div>
      </div>
    </main>
  );
}
