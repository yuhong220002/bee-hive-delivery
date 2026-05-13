import { defineConfig } from 'vitest/config'
import react from '@vitejs/plugin-react'
import path from 'path'

const apiProxyTarget = process.env.VITE_API_BASE_URL || 'http://localhost:12900'

export default defineConfig({
  base: "/",
  plugins: [react()],
  test: {
    environment: "jsdom",
  },
  resolve: {
    alias: {
      "@": path.resolve(__dirname, "./src"),
    },
  },
  server: {
    proxy: {
      "/api": {
        target: apiProxyTarget,
        changeOrigin: true,
        ws: true,
      },
    },
  },
  build: {
    outDir: "out",
    chunkSizeWarningLimit: 1200,
    rollupOptions: {
      output: {
        manualChunks(id) {
          const nm = "node_modules";
          if (!id.includes(nm)) return;
          const m = id.split(nm)[1];

          // ECharts 单独 chunk — 只在 analytics 页加载
          if (m.includes("/echarts") || m.includes("/zrender"))
            return "vendor-echarts";
          // XLSX 单独 chunk — 按需加载
          if (
            m.includes("/xlsx") ||
            m.includes("/adler-32") ||
            m.includes("/cfb") ||
            m.includes("/codepage") ||
            m.includes("/ssf")
          )
            return "vendor-xlsx";
          // React 核心
          if (
            m.includes("/react/") ||
            m.includes("/react-dom/") ||
            m.includes("/scheduler/")
          )
            return "vendor-react";
          // React Router
          if (m.includes("/react-router") || m.includes("/@remix-run"))
            return "vendor-router";
          // Lucide icons
          if (m.includes("/lucide-react")) return "vendor-lucide";
        },
      },
    },
  },
});
