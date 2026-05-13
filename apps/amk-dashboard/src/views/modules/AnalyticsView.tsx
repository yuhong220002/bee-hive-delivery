import { ANALYTICS_STATS } from '@/data/dashboard'
import EmptyHint from '@/components/widgets/EmptyHint'
import ModuleCard from '@/components/widgets/ModuleCard'

function AnalyticsView() {
  return (
    <>
      <ModuleCard title="运营分析" description="围绕触达、转化、活动执行结果和重点人群表现提供趋势视图。" chips={['转化率', '触达率', '人群表现']}>
        <div className="grid gap-3 md:grid-cols-3">
          {ANALYTICS_STATS.map(([label, value]) => (
            <div key={label} className="rounded-xl border border-border/80 bg-muted/50 p-4">
              <p className="text-xs text-muted-foreground">{label}</p>
              <p className="mt-2 text-2xl font-semibold text-foreground">{value}</p>
            </div>
          ))}
        </div>
      </ModuleCard>
      <ModuleCard title="分析说明" description="图表区域预留给真实活动、标签和触达数据接入。" chips={['空态设计']}>
        <EmptyHint title="真实运营图表待接入" description="当前保留了分析卡与指标位，后续接接口后可替换为活动漏斗、渠道表现、人群分层和文案转化趋势图。" />
      </ModuleCard>
    </>
  )
}

export default AnalyticsView
