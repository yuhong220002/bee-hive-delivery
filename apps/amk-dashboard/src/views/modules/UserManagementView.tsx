import { USER_SEGMENTS } from '@/data/dashboard'
import ModuleCard from '@/components/widgets/ModuleCard'
import StatusGrid from '@/components/widgets/StatusGrid'

function UserManagementView() {
  return (
    <>
      <ModuleCard title="用户管理" description="围绕机构、客户分层、活跃状态和业务目标人群管理用户资产。" chips={['高潜机构', '待激活客户', '复购重点']}>
        <StatusGrid items={[['累计机构客户', '4,286'], ['本周新增线索', '138'], ['高潜机构', '368'], ['待激活客户', '912']]} />
      </ModuleCard>
      <ModuleCard title="分层列表" description="用于展示机构分层、目标人群和运营优先级。" chips={['Mock 数据']}>
        <div className="space-y-3">
          {USER_SEGMENTS.map((segment) => (
            <div key={segment.label} className="rounded-xl border border-border/80 bg-muted/50 p-4">
              <div className="flex items-center justify-between">
                <p className="text-sm font-semibold text-foreground">{segment.label}</p>
                <p className="text-lg font-semibold text-foreground">{segment.count}</p>
              </div>
              <p className="mt-1 text-xs text-muted-foreground">后续可扩展来源、标签、跟进负责人、最近活动响应和预计转化字段</p>
            </div>
          ))}
        </div>
      </ModuleCard>
    </>
  )
}

export default UserManagementView
