"use client";

import Link from "next/link";
import { usePathname } from "next/navigation";
import { Menu } from "antd";
import type { MenuProps } from "antd";

export type NavItem = {
  key: string;
  label: string;
  href: string;
  icon?: React.ReactNode;
};

export function Sidebar({ title, items }: { title: string; items: NavItem[] }) {
  const pathname = usePathname();

  const menuItems: MenuProps["items"] = items.map((item) => ({
    key: item.key,
    icon: item.icon,
    label: <Link href={item.href}>{item.label}</Link>,
  }));

  const selected =
    items.find((item) => pathname === item.href)?.key ?? items[0]?.key;

  return (
    <aside className="flex h-full w-[260px] flex-col gap-6 border-r border-white/10 bg-black/40 px-6 py-8">
      <div className="text-lg font-semibold tracking-wide text-white">
        {title}
      </div>
      <Menu
        theme="dark"
        mode="inline"
        selectedKeys={selected ? [selected] : []}
        items={menuItems}
        className="bg-transparent text-white"
      />
    </aside>
  );
}
