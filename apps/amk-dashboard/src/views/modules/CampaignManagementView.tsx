import { CAMPAIGN_STATUS } from '@/data/dashboard'
import ModuleCard from '@/components/widgets/ModuleCard'
import SettingList from '@/components/widgets/SettingList'
import StatusGrid from '@/components/widgets/StatusGrid'

function CampaignManagementView() {
  return (
    <>
      <ModuleCard title="活动管理" description="管理活动执行、人群选择、触达渠道和审批状态。" chips={['执行中', '待审批', '待补文案']}>
        <StatusGrid items={CAMPAIGN_STATUS} />
      </ModuleCard>
      <ModuleCard title="活动执行要点" description="用于承接活动配置、协同说明和执行提醒。" chips={['Mock 数据']}>
        <SettingList items={[['目标人群', '高潜机构、待激活客户和医生沟通高响应人群'], ['触达渠道', '短信、企业微信、站内消息和运营人工跟进'], ['审批要求', '高预算活动需运营负责人和业务管理员双重确认'], ['复盘入口', '活动结束后自动进入 AI策略 / 活动数据汇总']]} />
      </ModuleCard>
    </>
  )
}

export default CampaignManagementView
