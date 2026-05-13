import ModuleCard from '@/components/widgets/ModuleCard'
import SettingList from '@/components/widgets/SettingList'
import StatusGrid from '@/components/widgets/StatusGrid'

function AiSettingsView() {
  return (
    <>
      <ModuleCard title="AI客服管理" description="维护客服回复规则、引用范围、转人工逻辑和风险控制策略。" chips={['回复规则', '知识范围', '风险兜底']}>
        <SettingList items={[['回复策略', '优先使用规范、专业、便于机构理解的表达，避免过度营销化措辞'], ['转人工条件', '订单核销异常、敏感投诉语义、高价值机构咨询、连续两轮未命中知识'], ['知识引用范围', '产品资料、FAQ、制度规则、售后 SOP 和活动支持文档'], ['风险识别策略', '命中敏感词、风险话术和高争议问题时强制提示人工审核']]} />
      </ModuleCard>
      <ModuleCard title="当前配置健康度" description="用于识别知识、规则和协同配置中的薄弱项。" chips={['建议 4 项']}>
        <StatusGrid items={[['产品知识覆盖率', '84%'], ['订单问题命中率', '76%'], ['转人工规则清晰度', '良好'], ['风险词维护状态', '待补充']]} />
      </ModuleCard>
    </>
  )
}

export default AiSettingsView
