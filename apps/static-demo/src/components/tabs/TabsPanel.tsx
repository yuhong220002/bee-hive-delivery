"use client";

import { useMemo, useState } from "react";

export type TabItem = {
  key: string;
  label: string;
  content: React.ReactNode;
  badge?: string;
};

export function TabsPanel({
  tabs,
  defaultActiveKey,
  extra,
  className,
  onChange,
}: {
  tabs: TabItem[];
  defaultActiveKey?: string;
  extra?: React.ReactNode;
  className?: string;
  onChange?: (key: string) => void;
}) {
  const initialKey = defaultActiveKey ?? tabs[0]?.key;
  const [activeKey, setActiveKey] = useState(initialKey);

  const activeTab = useMemo(
    () => tabs.find((tab) => tab.key === activeKey) ?? tabs[0],
    [activeKey, tabs],
  );

  return (
    <div className={`flex flex-col gap-5 ${className ?? ""}`}>
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div className="flex flex-wrap items-center gap-2 rounded-full border border-white/10 bg-black/40 p-1">
          {tabs.map((tab) => {
            const isActive = tab.key === activeKey;
            return (
              <button
                key={tab.key}
                type="button"
                onClick={() => {
                  setActiveKey(tab.key);
                  onChange?.(tab.key);
                }}
                className={`flex items-center gap-2 rounded-full px-4 py-2 text-sm transition ${
                  isActive
                    ? "bg-[var(--tech-primary)] text-white shadow-[0_10px_30px_rgba(0,102,255,0.35)]"
                    : "text-[var(--tech-muted)] hover:bg-white/10 hover:text-white"
                }`}
              >
                <span>{tab.label}</span>
                {tab.badge ? (
                  <span className="rounded-full border border-white/10 bg-black/30 px-2 py-0.5 text-[10px] uppercase tracking-[0.2em] text-[var(--tech-cyan)]">
                    {tab.badge}
                  </span>
                ) : null}
              </button>
            );
          })}
        </div>
        {extra}
      </div>
      <div>{activeTab?.content}</div>
    </div>
  );
}
