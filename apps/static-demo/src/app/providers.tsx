"use client";

import { ConfigProvider, theme } from "antd";

const techTheme = {
  token: {
    colorPrimary: "#0066ff",
    colorInfo: "#00ffff",
    colorBgBase: "#121212",
    colorTextBase: "#ffffff",
    colorBorder: "rgba(255, 255, 255, 0.12)",
    borderRadius: 12,
  },
  algorithm: theme.darkAlgorithm,
};

export function Providers({ children }: { children: React.ReactNode }) {
  return <ConfigProvider theme={techTheme}>{children}</ConfigProvider>;
}
