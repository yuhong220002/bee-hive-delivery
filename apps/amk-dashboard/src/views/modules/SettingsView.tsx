import { SETTINGS_ITEMS } from '@/data/dashboard'
import EmptyHint from '@/components/widgets/EmptyHint'
import ModuleCard from '@/components/widgets/ModuleCard'
import SettingList from '@/components/widgets/SettingList'

function SettingsView() {
  return (
    <>
      <ModuleCard title="设置" description="统一维护 AI、知识、接口和规则类配置。" chips={['AI配置', '知识配置', '接口配置', '规则配置']}>
        <SettingList items={SETTINGS_ITEMS} />
      </ModuleCard>
      <ModuleCard title="配置说明" description="首版先保留统一设置入口，后续可再拆分子域。" chips={['结构建议']}>
        <EmptyHint title="设置子域待细分" description="当配置项超过 3 类且存在独立审批、审计或运维流程时，建议拆成 AI 配置、知识配置、接口配置三个子页面。" />
      </ModuleCard>
    </>
  )
}

export default SettingsView
