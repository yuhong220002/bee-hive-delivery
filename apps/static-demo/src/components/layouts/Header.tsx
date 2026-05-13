"use client";

import Link from "next/link";
import { Button } from "antd";
import { LogoutOutlined } from "@ant-design/icons";

export function Header({
  title,
  subtitle,
}: {
  title: string;
  subtitle?: string;
}) {
  return (
    <header className="flex items-center justify-between border-b border-white/10 px-8 py-5">
      <div>
        <div className="text-2xl font-semibold text-white">{title}</div>
        {subtitle ? (
          <div className="mt-1 text-xs uppercase tracking-[0.3em] text-[var(--tech-muted)]">
            {subtitle}
          </div>
        ) : null}
      </div>
      <Link href="/">
        <Button icon={<LogoutOutlined />} type="primary">
          退出并返回入口
        </Button>
      </Link>
    </header>
  );
}
