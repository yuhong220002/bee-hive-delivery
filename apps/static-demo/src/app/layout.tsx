import "antd/dist/reset.css";
import "../styles/globals.css";

import type { Metadata } from "next";

import { Providers } from "./providers";

export const metadata: Metadata = {
  title: "XiaoYi Static Demo",
  description: "静态 Demo 展示（商户、平台展示、平台完整）",
};

export default function RootLayout({
  children,
}: {
  children: React.ReactNode;
}) {
  return (
    <html lang="zh-CN">
      <body>
        <Providers>
          <div className="main-shell">{children}</div>
        </Providers>
      </body>
    </html>
  );
}
