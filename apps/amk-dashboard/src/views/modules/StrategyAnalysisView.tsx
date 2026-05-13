import ModuleCard from '@/components/widgets/ModuleCard'
import SettingList from '@/components/widgets/SettingList'
import StatusGrid from '@/components/widgets/StatusGrid'

function StrategyAnalysisView() {
  return (
    <>
      <ModuleCard title="策略分析" description="查看策略对比、AB Test、异常识别和优化建议。" chips={['AB Test', '异常识别', '建议沉淀']}>
        <StatusGrid items={[['异常策略', '7 个'], ['AB Test 进行中', '8 组'], ['需人工复核', '3 个'], ['优质策略沉淀', '12 条']]} />
      </ModuleCard>
      <ModuleCard title="分析结论" description="用于沉淀问题、原因和建议结构。" chips={['结构化结论']}>
        <SettingList items={[['问题', '第 2 组活动在华北区域转化明显低于同期活动'], ['原因', '人群标签匹配度不足，且文案承诺与落地页内容不一致'], ['建议', '拆分医生沟通与机构采购两套文案，并复核对应人群包'], ['沉淀策略', '将高响应人群的内容结构固化为后续活动模板']]} />
      </ModuleCard>
    </>
  )
}

export default StrategyAnalysisView
