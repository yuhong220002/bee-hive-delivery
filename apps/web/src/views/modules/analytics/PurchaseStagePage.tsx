import { AnalyticsHeader } from './shared/AnalyticsHeader'
import { AnalyticsKPICards } from './shared/AnalyticsKPICards'
import { KeyMetricsGrid } from './shared/KeyMetricsGrid'
import { ConversionLineChart } from './shared/charts/conversionLineChart'
import { VerticalBarChart } from './shared/charts/verticalBarChart'
import { HorizontalBarChart } from './shared/charts/horizontalBarChart'
import { DonutChart } from './shared/charts/donutChart'

const PURCHASE_TREND = [
  { date: '03/09', 开口率: 46.2, 首购率: 21.8, 复购率: 8.2 },
  { date: '03/10', 开口率: 48.3, 首购率: 22.6, 复购率: 9.1 },
  { date: '03/11', 开口率: 45.8, 首购率: 21.5, 复购率: 8.6 },
  { date: '03/12', 开口率: 51.2, 首购率: 24.8, 复购率: 10.2 },
  { date: '03/13', 开口率: 49.1, 首购率: 23.5, 复购率: 9.4 },
  { date: '03/14', 开口率: 46.5, 首购率: 21.2, 复购率: 8.3 },
  { date: '03/15', 开口率: 50.3, 首购率: 23.8, 复购率: 9.6 },
]

const PURCHASE_DISTRIBUTION = [
  { name: '玻尿酸精华液', value: 42 },
  { name: 'VC美白套装', value: 28 },
  { name: '氨基酸洁面', value: 18 },
  { name: '抗皱眼霜', value: 8 },
  { name: '补水面膜', value: 4 },
]

const AVG_PRICE = [
  { label: '03/09', value: 285 },
  { label: '03/10', value: 312 },
  { label: '03/11', value: 298 },
  { label: '03/12', value: 356 },
  { label: '03/13', value: 328 },
  { label: '03/14', value: 305 },
  { label: '03/15', value: 328 },
]

const SOURCE_DATA = [
  { name: '公众号', value: 35 },
  { name: '小程序', value: 28 },
  { name: '视频号', value: 18 },
  { name: '线下门店', value: 12 },
  { name: '其他', value: 7 },
]

export function PurchaseStagePage() {
  return (
    <div className="space-y-4">
      <AnalyticsHeader stage="purchase" />
      <AnalyticsKPICards highlight="purchase" />
      <KeyMetricsGrid />

      <div className="grid gap-4 lg:grid-cols-2">
        <div className="rounded-xl border border-border/80 bg-white p-4">
          <p className="mb-1 text-xs font-semibold text-foreground">首购率趋势</p>
          <p className="mb-3 text-[10px] text-muted-foreground">首购用户在开口用户中的占比</p>
          <ConversionLineChart data={PURCHASE_TREND} series={['首购率']} height={180} />
        </div>

        <div className="rounded-xl border border-border/80 bg-white p-4">
          <p className="mb-1 text-xs font-semibold text-foreground">平均客单价</p>
          <p className="mb-3 text-[10px] text-muted-foreground">每日首购用户平均订单金额</p>
          <VerticalBarChart data={AVG_PRICE} colors={['#22c55e']} valueSuffix="元" height={180} />
        </div>
      </div>

      <div className="grid gap-4 lg:grid-cols-2">
        <div className="rounded-xl border border-border/80 bg-white p-4">
          <p className="mb-1 text-xs font-semibold text-foreground">购买商品分布</p>
          <p className="mb-3 text-[10px] text-muted-foreground">Top 5 商品销量占比</p>
          <div className="flex gap-4">
            <div className="w-1/2">
              <DonutChart data={PURCHASE_DISTRIBUTION} colors={['#6366f1', '#8b5cf6', '#3b82f6', '#22c55e', '#f59e0b']} height={160} />
            </div>
            <div className="flex w-1/2 flex-col justify-center gap-1.5 pr-2">
              {PURCHASE_DISTRIBUTION.map((d, i) => (
                <div key={d.name} className="flex items-center gap-1.5">
                  <span className="h-2 w-2 shrink-0 rounded-full" style={{ backgroundColor: ['#6366f1', '#8b5cf6', '#3b82f6', '#22c55e', '#f59e0b'][i] }} />
                  <span className="flex-1 truncate text-[10px] text-muted-foreground">{d.name}</span>
                  <span className="text-[10px] font-medium text-foreground">{d.value}%</span>
                </div>
              ))}
            </div>
          </div>
        </div>

        <div className="rounded-xl border border-border/80 bg-white p-4">
          <p className="mb-1 text-xs font-semibold text-foreground">首购用户来源分布</p>
          <p className="mb-3 text-[10px] text-muted-foreground">各渠道占比</p>
          <HorizontalBarChart data={SOURCE_DATA} colors={['#22c55e', '#6366f1', '#3b82f6', '#f59e0b', '#94a3b8']} height={160} />
        </div>
      </div>
    </div>
  )
}
