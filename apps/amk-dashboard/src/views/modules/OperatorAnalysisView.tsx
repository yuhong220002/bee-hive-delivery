import ModuleCard from '@/components/widgets/ModuleCard'
import SettingList from '@/components/widgets/SettingList'
import StatusGrid from '@/components/widgets/StatusGrid'

function OperatorAnalysisView() {
  return (
    <>
      <ModuleCard title="经营分析" description="围绕趋势变化、问题归因和动作建议输出结构化结论。" chips={['风险预警', '问题归因', '动作建议']}>
        <StatusGrid items={[['高风险事项', '2 项'], ['待决策事项', '5 项'], ['建议已采纳', '3 项'], ['本周归因完成', '9 个']]} />
      </ModuleCard>
      <ModuleCard title="问题 - 原因 - 建议" description="用于沉淀经营分析链路和执行建议。" chips={['结构化分析']}>
        <SettingList items={[['问题', '华东区域本周订单异常率上升，经营目标达成受影响'], ['原因', '订单流转延迟叠加局部库存波动，导致执行侧转化下降'], ['建议', '优先处理高价值区域库存协调，并将异常订单提前进入人工核查池'], ['执行优先级', '建议在本周内完成供应链协调和异常订单专项复盘']]} />
      </ModuleCard>
    </>
  )
}

export default OperatorAnalysisView
