import { AnalyticsHeader } from './shared/AnalyticsHeader'
import { AnalyticsKPICards } from './shared/AnalyticsKPICards'
import { KeyMetricsGrid } from './shared/KeyMetricsGrid'
import { ConversionLineChart } from './shared/charts/conversionLineChart'
import { HorizontalBarChart } from './shared/charts/horizontalBarChart'

const REFERRAL_TREND = [
  { date: '03/09', 裂变率: 14.2, 裂变系数: 1.5 },
  { date: '03/10', 裂变率: 15.1, 裂变系数: 1.6 },
  { date: '03/11', 裂变率: 14.6, 裂变系数: 1.5 },
  { date: '03/12', 裂变率: 16.8, 裂变系数: 1.9 },
  { date: '03/13', 裂变率: 15.5, 裂变系数: 1.7 },
  { date: '03/14', 裂变率: 14.2, 裂变系数: 1.5 },
  { date: '03/15', 裂变率: 16.2, 裂变系数: 1.8 },
]

const CHANNEL_DATA = [
  { name: '微信分享', value: 45 },
  { name: '朋友圈', value: 25 },
  { name: '社群传播', value: 20 },
  { name: '二维码', value: 10 },
]

export function ReferralStagePage() {
  return (
    <div className="space-y-4">
      <AnalyticsHeader stage="referral" />
      <AnalyticsKPICards highlight="referral" />
      <KeyMetricsGrid />

      <div className="grid gap-4 lg:grid-cols-2">
        <div className="rounded-xl border border-border/80 bg-white p-4">
          <p className="mb-1 text-xs font-semibold text-foreground">裂变率趋势</p>
          <p className="mb-3 text-[10px] text-muted-foreground">裂变用户在复购用户中的占比</p>
          <ConversionLineChart data={REFERRAL_TREND} series={['裂变率']} height={180} />
        </div>

        <div className="rounded-xl border border-border/80 bg-white p-4">
          <p className="mb-1 text-xs font-semibold text-foreground">裂变渠道分布</p>
          <p className="mb-3 text-[10px] text-muted-foreground">各渠道占比</p>
          <HorizontalBarChart data={CHANNEL_DATA} colors={['#ec4899', '#8b5cf6', '#3b82f6', '#94a3b8']} height={140} />
        </div>
      </div>
    </div>
  )
}
