export type TrendPoint = {
  label: string;
  value: number;
};

export function TrendChart({ data }: { data: TrendPoint[] }) {
  const max = Math.max(...data.map((item) => item.value), 1);

  return (
    <div className="chart-panel">
      <div className="flex items-end gap-3">
        {data.map((item) => (
          <div key={item.label} className="flex flex-1 flex-col gap-2">
            <div
              className="rounded-lg bg-[var(--tech-primary)]/60"
              style={{ height: `${(item.value / max) * 120 + 24}px` }}
            />
            <span className="text-center text-xs text-[var(--tech-muted)]">
              {item.label}
            </span>
          </div>
        ))}
      </div>
    </div>
  );
}
