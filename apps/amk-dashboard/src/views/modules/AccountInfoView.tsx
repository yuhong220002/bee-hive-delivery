import { ACCOUNT_OVERVIEW } from '@/data/dashboard'
import ModuleCard from '@/components/widgets/ModuleCard'
import SettingList from '@/components/widgets/SettingList'
import StatusGrid from '@/components/widgets/StatusGrid'

function AccountInfoView() {
  return (
    <>
      <ModuleCard title="账号信息" description="查看当前账号、组织、岗位和安全状态。" chips={['账号资料', '组织资料']}>
        <SettingList items={ACCOUNT_OVERVIEW} />
      </ModuleCard>
      <ModuleCard title="访问与协同状态" description="预留给账号范围、组织协同和安全配置。" chips={['后续扩展']}>
        <StatusGrid items={[['可访问业务域', '6 个'], ['当前角色', '业务管理员'], ['最近登录设备', '2 台'], ['安全提醒', '正常']]} />
      </ModuleCard>
    </>
  )
}

export default AccountInfoView
