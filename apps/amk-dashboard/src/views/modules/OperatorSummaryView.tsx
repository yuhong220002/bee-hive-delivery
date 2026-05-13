import { OPERATOR_SUMMARY } from '@/data/dashboard'
import ModuleCard from '@/components/widgets/ModuleCard'
import StatusGrid from '@/components/widgets/StatusGrid'

function OperatorSummaryView() {
  return (
    <>
      <ModuleCard title="经营数据汇总" description="汇总 CRM、ERP、订单和 BI 核心经营指标。" chips={['CRM', 'ERP', '订单', 'BI']}>
        <StatusGrid items={OPERATOR_SUMMARY} />
      </ModuleCard>
      <ModuleCard title="经营摘要说明" description="用于承接趋势看板和指标钻取入口。" chips={['待接图表']}>
        <div className="rounded-xl border border-border/80 bg-muted/50 p-4">
          <p className="text-sm leading-6 text-foreground">当前页面负责完整经营指标面和横向摘要。总览页只保留经营摘要，详细指标和维度拆解在本页展开。</p>
        </div>
      </ModuleCard>
    </>
  )
}

export default OperatorSummaryView
