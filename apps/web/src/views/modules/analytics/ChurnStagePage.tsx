import { AnalyticsHeader } from './shared/AnalyticsHeader'
import { AnalyticsKPICards } from './shared/AnalyticsKPICards'
import { KeyMetricsGrid } from './shared/KeyMetricsGrid'
import { ConversionLineChart } from './shared/charts/conversionLineChart'
import { HorizontalBarChart } from './shared/charts/horizontalBarChart'

const CHURN_TREND = [
  { date: '03/09', 流失率: 4.2, 挽回率: 11.2 },
  { date: '03/10', 流失率: 4.5, 挽回率: 12.1 },
  { date: '03/11', 流失率: 4.3, 挽回率: 11.8 },
  { date: '03/12', 流失率: 5.1, 挽回率: 13.2 },
  { date: '03/13', 流失率: 4.6, 挽回率: 12.0 },
  { date: '03/14', 流失率: 4.8, 挽回率: 12.5 },
  { date: '03/15', 流失率: 4.9, 挽回率: 12.3 },
]

const CITY_DATA = [
  { name: '上海', value: 22 },
  { name: '北京', value: 18 },
  { name: '广州', value: 15 },
  { name: '深圳', value: 12 },
  { name: '杭州', value: 10 },
  { name: '成都', value: 8 },
  { name: '其他', value: 15 },
]

const LEVEL_DATA = [
  { name: '钻石会员', value: 18 },
  { name: '金卡会员', value: 25 },
  { name: '银卡会员', value: 32 },
  { name: '普通会员', value: 25 },
]

export function ChurnStagePage() {
  return (
    <div className="space-y-4">
      <AnalyticsHeader stage="churn" />
      <AnalyticsKPICards highlight="churn" />
      <KeyMetricsGrid />

      <div className="grid gap-4 lg:grid-cols-2">
        <div className="rounded-xl border border-border/80 bg-white p-4">
          <p className="mb-1 text-xs font-semibold text-foreground">流失率与挽回率趋势</p>
          <p className="mb-3 text-[10px] text-muted-foreground">每日流失率及挽回率</p>
          <ConversionLineChart data={CHURN_TREND} series={['流失率', '挽回率']} height={180} />
        </div>

        <div className="rounded-xl border border-border/80 bg-white p-4">
          <p className="mb-1 text-xs font-semibold text-foreground">流失用户城市分布</p>
          <p className="mb-3 text-[10px] text-muted-foreground">各城市占比</p>
          <HorizontalBarChart data={CITY_DATA} colors={['#ef4444', '#f87171', '#fca5a5', '#fecaca', '#fee2e2', '#fecaca', '#fee2e2']} height={160} />
        </div>
      </div>

      <div className="rounded-xl border border-border/80 bg-white p-4">
        <p className="mb-1 text-xs font-semibold text-foreground">流失用户等级分布</p>
        <p className="mb-3 text-[10px] text-muted-foreground">各会员等级流失占比</p>
        <HorizontalBarChart data={LEVEL_DATA} colors={['#ef4444', '#f87171', '#fca5a5', '#fecaca']} height={120} />
      </div>
    </div>
  )
}
