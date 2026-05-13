import { TrendingUp, TrendingDown } from 'lucide-react'

export function KeyMetricsGrid() {
  return (
    <div className="grid grid-cols-2 gap-4 lg:grid-cols-6">
      {[
        { label: '平均开口天数', value: '4.2 天', sub: '从入域到首次开口', up: null },
        { label: '平均首购时长', value: '18 天', sub: '从入域到首购', up: null },
        { label: '平均复购周期', value: '28 天', sub: '首购到复购', up: null },
        { label: '平均客单价', value: '¥328', sub: '整体平均', up: true, change: '+8.6%' },
        { label: '整体转化率', value: '44.8%', sub: '开口→首购', up: true, change: '+5.2%' },
        { label: '裂变系数', value: '1.8', sub: '人均带来新用户', up: true, change: '+0.2' },
      ].map((item) => (
        <div key={item.label} className="rounded-lg border border-border/50 bg-muted/20 p-3">
          <p className="text-[10px] text-muted-foreground">{item.label}</p>
          <div className="mt-1 flex items-baseline gap-1.5">
            <p className="text-base font-semibold text-foreground">{item.value}</p>
            {item.change && (
              <span className={`flex items-center gap-0.5 text-[10px] font-medium ${item.up ? 'text-success' : 'text-destructive'}`}>
                {item.up ? <TrendingUp className="h-3 w-3" /> : <TrendingDown className="h-3 w-3" />}
                {item.change}
              </span>
            )}
          </div>
          <p className="mt-0.5 text-[10px] text-muted-foreground">{item.sub}</p>
        </div>
      ))}
    </div>
  )
}
