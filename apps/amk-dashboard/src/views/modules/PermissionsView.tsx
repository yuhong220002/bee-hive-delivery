import { ROLE_DESCRIPTIONS } from '@/data/dashboard'
import EmptyHint from '@/components/widgets/EmptyHint'
import ModuleCard from '@/components/widgets/ModuleCard'

function PermissionsView() {
  return (
    <>
      <ModuleCard title="权限管理" description="管理角色、成员、菜单访问范围和数据权限。" chips={['业务管理员', '运营负责人', '客服主管']}>
        <div className="space-y-3">
          {ROLE_DESCRIPTIONS.map(([role, desc]) => (
            <div key={role} className="rounded-xl border border-border/80 bg-muted/50 p-4">
              <p className="text-sm font-semibold text-foreground">{role}</p>
              <p className="mt-1 text-sm leading-6 text-muted-foreground">{desc}</p>
            </div>
          ))}
        </div>
      </ModuleCard>
      <ModuleCard title="成员与授权" description="保留成员导入、授权审批和审计入口。" chips={['空态']}>
        <EmptyHint title="成员协作入口待接入" description="后续可扩展成员导入、岗位授权、数据范围设置、审批流和审计记录。" />
      </ModuleCard>
    </>
  )
}

export default PermissionsView
