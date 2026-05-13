import { ChevronRight } from 'lucide-react'

const STAGE_LABELS: Record<string, string> = {
  total: '全量用户',
  active: '开口用户',
  purchase: '首购用户',
  repurchase: '复购用户',
  referral: '裂变用户',
  churn: '流失用户',
}

export function AnalyticsHeader({ stage }: { stage: string }) {
  const stageLabel = STAGE_LABELS[stage] ?? stage

  return (
    <div className="flex items-center gap-1.5 pb-3">
      <span className="text-xs text-muted-foreground">运营分析</span>
      <ChevronRight className="h-3 w-3 text-muted-foreground" />
      <span className="text-sm font-semibold text-foreground">{stageLabel}</span>
    </div>
  )
}
