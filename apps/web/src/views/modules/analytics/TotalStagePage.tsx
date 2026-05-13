import { AnalyticsHeader } from './shared/AnalyticsHeader'
import { AnalyticsKPICards } from './shared/AnalyticsKPICards'
import { KeyMetricsGrid } from './shared/KeyMetricsGrid'
import { LifecycleTrendChart } from './shared/charts/lifecycleTrendChart'
import { HorizontalBarChart } from './shared/charts/horizontalBarChart'

const LIFE_CYCLE_TREND = [
  { date: '03/09', 入域: 186, 激活: 142, 开口: 86, 首购: 38, 复购: 12, 裂变: 5 },
  { date: '03/10', 入域: 203, 激活: 158, 开口: 95, 首购: 42, 复购: 15, 裂变: 8 },
  { date: '03/11', 入域: 178, 激活: 136, 开口: 82, 首购: 36, 复购: 13,裂变: 6 },
  { date: '03/12', 入域: 245, 激活: 192, 开口: 108, 首购: 52, 复购: 18,裂变: 12 },
  { date: '03/13', 入域: 198, 激活: 155, 开口: 96, 首购: 45, 复购: 16,裂变: 9 },
  { date: '03/14', 入域: 156, 激活: 120, 开口: 72, 首购: 32, 复购: 11,裂变: 6 },
  { date: '03/15', 入域: 212, 激活: 165, 开口: 98, 首购: 48, 复购: 17,裂变: 10 },
]

const SOURCE_DATA = [
  { name: '公众号', value: 35 },
  { name: '小程序', value: 28 },
  { name: '视频号', value: 18 },
  { name: '线下门店', value: 12 },
  { name: '其他', value: 7 },
]

export function TotalStagePage() {
  return (
    <div className="space-y-4">
      <AnalyticsHeader stage="total" />
      <AnalyticsKPICards highlight="total" />
      <KeyMetricsGrid />

      <div className="grid gap-4 lg:grid-cols-2">
        <div className="rounded-xl border border-border/80 bg-white p-4">
          <p className="mb-1 text-xs font-semibold text-foreground">每日新增入域用户趋势</p>
          <p className="mb-3 text-[10px] text-muted-foreground">每日入域用户人数</p>
          <LifecycleTrendChart data={LIFE_CYCLE_TREND} height={200} />
        </div>

        <div className="rounded-xl border border-border/80 bg-white p-4">
          <p className="mb-1 text-xs font-semibold text-foreground">用户来源分布</p>
          <p className="mb-3 text-[10px] text-muted-foreground">各渠道占比</p>
          <HorizontalBarChart data={SOURCE_DATA} colors={['#6366f1', '#8b5cf6', '#3b82f6', '#22c55e', '#94a3b8']} height={160} />
        </div>
      </div>
    </div>
  )
}
