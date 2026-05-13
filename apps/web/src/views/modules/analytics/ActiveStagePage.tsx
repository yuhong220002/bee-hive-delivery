import { AnalyticsHeader } from './shared/AnalyticsHeader'
import { AnalyticsKPICards } from './shared/AnalyticsKPICards'
import { KeyMetricsGrid } from './shared/KeyMetricsGrid'
import { ConversionLineChart } from './shared/charts/conversionLineChart'
import { VerticalBarChart } from './shared/charts/verticalBarChart'
import { HorizontalBarChart } from './shared/charts/horizontalBarChart'

const CONVERSION_TREND = [
  { date: '03/09', 开口率: 46.2, 首购率: 21.8, 复购率: 8.2 },
  { date: '03/10', 开口率: 48.3, 首购率: 22.6, 复购率: 9.1 },
  { date: '03/11', 开口率: 45.8, 首购率: 21.5, 复购率: 8.6 },
  { date: '03/12', 开口率: 51.2, 首购率: 24.8, 复购率: 10.2 },
  { date: '03/13', 开口率: 49.1, 首购率: 23.5, 复购率: 9.4 },
  { date: '03/14', 开口率: 46.5, 首购率: 21.2, 复购率: 8.3 },
  { date: '03/15', 开口率: 50.3, 首购率: 23.8, 复购率: 9.6 },
]

const DIALOGUE_ROUNDS = [
  { label: '03/09', value: 3.2 },
  { label: '03/10', value: 4.1 },
  { label: '03/11', value: 3.8 },
  { label: '03/12', value: 5.2 },
  { label: '03/13', value: 4.5 },
  { label: '03/14', value: 3.9 },
  { label: '03/15', value: 4.8 },
]

const SOURCE_DATA = [
  { name: '公众号', value: 35 },
  { name: '小程序', value: 28 },
  { name: '视频号', value: 18 },
  { name: '线下门店', value: 12 },
  { name: '其他', value: 7 },
]

export function ActiveStagePage() {
  return (
    <div className="space-y-4">
      <AnalyticsHeader stage="active" />
      <AnalyticsKPICards highlight="active" />
      <KeyMetricsGrid />

      <div className="grid gap-4 lg:grid-cols-2">
        <div className="rounded-xl border border-border/80 bg-white p-4">
          <p className="mb-1 text-xs font-semibold text-foreground">开口率趋势</p>
          <p className="mb-3 text-[10px] text-muted-foreground">开口用户在入域用户中的占比</p>
          <ConversionLineChart data={CONVERSION_TREND} series={['开口率']} height={180} />
        </div>

        <div className="rounded-xl border border-border/80 bg-white p-4">
          <p className="mb-1 text-xs font-semibold text-foreground">人均对话轮次</p>
          <p className="mb-3 text-[10px] text-muted-foreground">每日开口用户平均对话轮数</p>
          <VerticalBarChart data={DIALOGUE_ROUNDS} colors={['#3b82f6']} valueSuffix="轮" height={180} />
        </div>
      </div>

      <div className="rounded-xl border border-border/80 bg-white p-4">
        <p className="mb-1 text-xs font-semibold text-foreground">开口用户来源分布</p>
        <p className="mb-3 text-[10px] text-muted-foreground">各渠道占比</p>
        <HorizontalBarChart data={SOURCE_DATA} colors={['#3b82f6', '#6366f1', '#22c55e', '#f59e0b', '#94a3b8']} height={140} />
      </div>
    </div>
  )
}
