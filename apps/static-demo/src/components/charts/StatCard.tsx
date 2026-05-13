import { ArrowUpOutlined, ArrowDownOutlined } from "@ant-design/icons";

export function StatCard({
  title,
  value,
  trend,
}: {
  title: string;
  value: string;
  trend?: { direction: "up" | "down"; value: string };
}) {
  const TrendIcon = trend?.direction === "down" ? ArrowDownOutlined : ArrowUpOutlined;
  const trendColor = trend?.direction === "down" ? "#ff6b6b" : "#00ffff";

  return (
    <div className="glass-card flex flex-col gap-3 p-5">
      <div className="text-xs uppercase tracking-[0.2em] text-[var(--tech-muted)]">
        {title}
      </div>
      <div className="text-3xl font-semibold text-white">{value}</div>
      {trend ? (
        <div className="flex items-center gap-2 text-xs" style={{ color: trendColor }}>
          <TrendIcon />
          <span>{trend.value}</span>
        </div>
      ) : null}
    </div>
  );
}
