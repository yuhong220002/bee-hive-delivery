import { AnalyticsHeader } from './shared/AnalyticsHeader'
import { AnalyticsKPICards } from './shared/AnalyticsKPICards'
import { KeyMetricsGrid } from './shared/KeyMetricsGrid'
import { ConversionLineChart } from './shared/charts/conversionLineChart'
import { VerticalBarChart } from './shared/charts/verticalBarChart'
import { HorizontalBarChart } from './shared/charts/horizontalBarChart'

const REPURCHASE_TREND = [
  { date: '03/09', 开口率: 46.2, 首购率: 21.8, 复购率: 8.2 },
  { date: '03/10', 开口率: 48.3, 首购率: 22.6, 复购率: 9.1 },
  { date: '03/11', 开口率: 45.8, 首购率: 21.5, 复购率: 8.6 },
  { date: '03/12', 开口率: 51.2, 首购率: 24.8, 复购率: 10.2 },
  { date: '03/13', 开口率: 49.1, 首购率: 23.5, 复购率: 9.4 },
  { date: '03/14', 开口率: 46.5, 首购率: 21.2, 复购率: 8.3 },
  { date: '03/15', 开口率: 50.3, 首购率: 23.8, 复购率: 9.6 },
]

const REPURCHASE_INTERVAL = [
  { label: '7天内', value: 35 },
  { label: '8-14天', value: 28 },
  { label: '15-30天', value: 22 },
  { label: '31-60天', value: 10 },
  { label: '60天+', value: 5 },
]

const SOURCE_DATA = [
  { name: '公众号', value: 35 },
  { name: '小程序', value: 28 },
  { name: '视频号', value: 18 },
  { name: '线下门店', value: 12 },
  { name: '其他', value: 7 },
]

export function RepurchaseStagePage() {
  return (
    <div className="space-y-4">
      <AnalyticsHeader stage="repurchase" />
      <AnalyticsKPICards highlight="repurchase" />
      <KeyMetricsGrid />

      <div className="grid gap-4 lg:grid-cols-2">
        <div className="rounded-xl border border-border/80 bg-white p-4">
          <p className="mb-1 text-xs font-semibold text-foreground">复购率趋势</p>
          <p className="mb-3 text-[10px] text-muted-foreground">复购用户在首购用户中的占比</p>
          <ConversionLineChart data={REPURCHASE_TREND} series={['复购率']} height={180} />
        </div>

        <div className="rounded-xl border border-border/80 bg-white p-4">
          <p className="mb-1 text-xs font-semibold text-foreground">复购周期分布</p>
          <p className="mb-3 text-[10px] text-muted-foreground">首购到复购的时间间隔</p>
          <VerticalBarChart data={REPURCHASE_INTERVAL} colors={['#f59e0b']} valueSuffix="%" height={180} />
        </div>
      </div>

      <div className="rounded-xl border border-border/80 bg-white p-4">
        <p className="mb-1 text-xs font-semibold text-foreground">复购用户来源分布</p>
        <p className="mb-3 text-[10px] text-muted-foreground">各渠道占比</p>
        <HorizontalBarChart data={SOURCE_DATA} colors={['#f59e0b', '#6366f1', '#3b82f6', '#22c55e', '#94a3b8']} height={140} />
      </div>
    </div>
  )
}
