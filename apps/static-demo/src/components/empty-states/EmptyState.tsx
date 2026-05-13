import { Empty } from "antd";

export function EmptyState({ title, description }: { title: string; description: string }) {
  return (
    <div className="glass-card flex min-h-[180px] flex-col items-center justify-center gap-3 p-8 text-center">
      <Empty description={false} />
      <div className="text-base font-semibold text-white">{title}</div>
      <p className="text-sm text-[var(--tech-muted)]">{description}</p>
    </div>
  );
}
