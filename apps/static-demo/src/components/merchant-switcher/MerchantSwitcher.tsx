"use client";

import { Select } from "antd";

export type MerchantOption = {
  value: string;
  label: string;
  status?: string;
};

export function MerchantSwitcher({
  label = "商户范围",
  value,
  options,
  onChange,
}: {
  label?: string;
  value: string;
  options: MerchantOption[];
  onChange?: (value: string) => void;
}) {
  return (
    <div className="flex flex-wrap items-center gap-3 rounded-2xl border border-white/10 bg-black/40 px-4 py-3">
      <div className="text-xs uppercase tracking-[0.2em] text-[var(--tech-muted)]">
        {label}
      </div>
      <Select
        value={value}
        onChange={onChange}
        options={options.map((option) => ({
          label: option.label,
          value: option.value,
        }))}
        className="min-w-[220px]"
        size="middle"
      />
    </div>
  );
}
