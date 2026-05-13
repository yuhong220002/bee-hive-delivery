import { AnalyticsKPICards } from './shared/AnalyticsKPICards'
import { LifecycleFunnelChart } from './shared/lifecycleFunnelChart'
import { LifecycleTrendChart } from './shared/charts/lifecycleTrendChart'

const LIFE_CYCLE_TREND = [
  { date: '03/09', 入域: 186, 激活: 142, 开口: 86, 首购: 38, 复购: 12, 裂变: 5 },
  { date: '03/10', 入域: 203, 激活: 158, 开口: 95, 首购: 42, 复购: 15, 裂变: 8 },
  { date: '03/11', 入域: 178, 激活: 136, 开口: 82, 首购: 36, 复购: 13, 裂变: 6 },
  { date: '03/12', 入域: 245, 激活: 192, 开口: 108, 首购: 52, 复购: 18, 裂变: 12 },
  { date: '03/13', 入域: 198, 激活: 155, 开口: 96, 首购: 45, 复购: 16, 裂变: 9 },
  { date: '03/14', 入域: 156, 激活: 120, 开口: 72, 首购: 32, 复购: 11, 裂变: 6 },
  { date: '03/15', 入域: 212, 激活: 165, 开口: 98, 首购: 48, 复购: 17, 裂变: 10 },
]

export function AnalyticsOverviewPage() {
  return (
    <div className="space-y-4">
      <div className="flex items-center justify-between">
        <p className="text-sm font-semibold text-foreground">运营分析</p>
        <span className="rounded-md border border-border/70 bg-muted/30 px-2.5 py-1 text-xs text-muted-foreground">2024-03-09 至 2024-03-15</span>
      </div>

      <AnalyticsKPICards />

      <div className="grid gap-4 lg:grid-cols-2">
        <div className="rounded-xl border border-border/80 bg-white p-4">
          <p className="mb-1 text-xs font-semibold text-foreground">用户生命周期漏斗</p>
          <p className="mb-3 text-[10px] text-muted-foreground">点击各阶段进入详情页</p>
          <LifecycleFunnelChart />
        </div>

        <div className="rounded-xl border border-border/80 bg-white p-4">
          <p className="mb-1 text-xs font-semibold text-foreground">各阶段每日趋势</p>
          <p className="mb-3 text-[10px] text-muted-foreground">堆叠柱状图 — 每日各阶段人数</p>
          <LifecycleTrendChart data={LIFE_CYCLE_TREND} height={260} />
        </div>
      </div>
    </div>
  )
}
