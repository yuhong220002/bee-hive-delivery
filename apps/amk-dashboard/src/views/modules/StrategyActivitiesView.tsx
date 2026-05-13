import { STRATEGY_SUMMARY } from '@/data/dashboard'
import EmptyHint from '@/components/widgets/EmptyHint'
import ModuleCard from '@/components/widgets/ModuleCard'
import StatusGrid from '@/components/widgets/StatusGrid'

function StrategyActivitiesView() {
  return (
    <>
      <ModuleCard title="活动数据汇总" description="聚合活动、人群、渠道和区域维度的执行结果。" chips={['活动维度', '渠道维度', '区域维度']}>
        <StatusGrid items={STRATEGY_SUMMARY} />
      </ModuleCard>
      <ModuleCard title="汇总视图" description="图表与表格区域用于承接真实活动数据和拆解维度。" chips={['空态设计']}>
        <EmptyHint title="活动汇总图表待接入" description="后续可替换为活动趋势图、区域对比表、人群包命中效果和渠道贡献结构。" />
      </ModuleCard>
    </>
  )
}

export default StrategyActivitiesView
