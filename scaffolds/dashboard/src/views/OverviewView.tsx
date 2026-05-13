import StatCard from '@/components/widgets/StatCard'
import ModuleCard from '@/components/widgets/ModuleCard'

function OverviewView() {
  return (
    <div className="space-y-4">
      <div className="grid gap-4 md:grid-cols-4">
        <StatCard label="总用户数" value="12,680" delta="+12.5%" tone="success" />
        <StatCard label="活跃用户" value="8,420" delta="+8.2%" tone="success" />
        <StatCard label="转化率" value="3.2%" delta="-0.3%" tone="warning" />
        <StatCard label="营收" value="¥256,800" delta="+15.8%" tone="success" />
      </div>

      <div className="grid gap-4 md:grid-cols-2">
        <ModuleCard title="数据趋势">
          <div className="flex h-48 items-center justify-center text-muted-foreground">图表区域</div>
        </ModuleCard>
        <ModuleCard title="最新动态">
          <div className="space-y-3">
            {[1, 2, 3].map((i) => (
              <div key={i} className="flex items-center gap-3 rounded-lg border border-border/60 p-3">
                <div className="h-10 w-10 rounded-full bg-muted" />
                <div className="flex-1">
                  <p className="text-sm font-medium text-foreground">示例数据 {i}</p>
                  <p className="text-xs text-muted-foreground">描述信息</p>
                </div>
              </div>
            ))}
          </div>
        </ModuleCard>
      </div>
    </div>
  )
}

export default OverviewView
