import { ROLE_DESCRIPTIONS } from '@/data/dashboard'
import EmptyHint from '@/components/widgets/EmptyHint'
import ModuleCard from '@/components/widgets/ModuleCard'

function PermissionsView() {
  return (
    <div className="space-y-6">
      <ModuleCard title="权限管理" description="管理成员角色和模块访问范围。" chips={['管理员', '运营', '客服主管']}>
        <div className="space-y-3">
          {ROLE_DESCRIPTIONS.map(([role, desc]) => (
            <div key={role} className="rounded-xl border border-border/80 bg-muted/50 p-4">
              <p className="text-sm font-semibold text-foreground">{role}</p>
              <p className="mt-1 text-sm leading-6 text-muted-foreground">{desc}</p>
            </div>
          ))}
        </div>
      </ModuleCard>
      <ModuleCard title="成员邀请" description="保留权限和成员扩展入口。" chips={['空态']}>
        <EmptyHint title="成员协作入口待接入" description="后续可扩展成员邀请、角色分配、模块粒度授权和审计记录。" />
      </ModuleCard>
    </div>
  )
}

export default PermissionsView
