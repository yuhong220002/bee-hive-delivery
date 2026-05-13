import ModuleCard from '@/components/widgets/ModuleCard'

function SettingsView() {
  return (
    <div className="space-y-4">
      <ModuleCard title="系统设置">
        <p className="text-sm text-muted-foreground">系统设置内容</p>
      </ModuleCard>
    </div>
  )
}

export default SettingsView
