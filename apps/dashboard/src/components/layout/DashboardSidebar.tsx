import { Search, Sparkles } from 'lucide-react'
import { NavLink } from 'react-router-dom'
import { NAV_GROUPS } from '@/data/navigation'
import BrandMark from './BrandMark'

function DashboardSidebar() {
  return (
    <aside className="hidden w-[208px] shrink-0 flex-col overflow-hidden border-r border-border/70 bg-transparent pr-4 md:flex">
      <div className="mb-4 px-1 py-1.5">
        <BrandMark />
      </div>

      <div className="mb-3">
        <div className="flex items-center gap-2 rounded-md border border-border/70 bg-white/70 px-2.5 py-2">
          <Search className="h-4 w-4 text-muted-foreground" />
          <span className="text-[12px] leading-[18px] text-muted-foreground">搜索页面、会话或设置</span>
        </div>
      </div>

      <div className="min-h-0 flex-1 space-y-4 overflow-auto pr-1">
        {NAV_GROUPS.map((group) => (
          <div key={group.title}>
            <p className="mb-1.5 px-2 text-[10px] font-semibold uppercase tracking-[0.16em] text-muted-foreground/70">{group.title}</p>
            <div className="space-y-0.5">
              {group.items.map((item) => {
                const Icon = item.icon
                return (
                  <NavLink
                    key={item.key}
                    to={item.path}
                    end={item.path === '/'}
                    className={({ isActive }) =>
                      `block w-full border-l-2 px-2.5 py-2 text-left transition-colors ${
                        isActive
                          ? 'border-primary text-primary'
                          : 'border-transparent text-muted-foreground hover:text-foreground'
                      }`
                    }
                  >
                    {({ isActive }) => (
                      <div className="flex items-center gap-2.5">
                        <Icon className={`h-4 w-4 shrink-0 ${isActive ? 'text-primary' : 'text-muted-foreground'}`} />
                        <p className={`truncate text-sm ${isActive ? 'font-semibold text-foreground' : 'font-medium text-inherit'}`}>{item.label}</p>
                      </div>
                    )}
                  </NavLink>
                )
              })}
            </div>
          </div>
        ))}
      </div>

      <div className="mt-3 rounded-lg border border-border/70 bg-muted/35 p-3">
        <div className="mb-2 flex items-center gap-2">
          <div className="flex h-8 w-8 items-center justify-center rounded-md bg-brand-soft text-primary">
            <Sparkles className="h-4 w-4" />
          </div>
          <div>
            <p className="text-xs font-semibold text-foreground">私域增长计划</p>
            <p className="text-[11px] text-muted-foreground">本月 AI 运营效率提升 18%</p>
          </div>
        </div>
        <button className="w-full rounded-md border border-border/70 bg-white px-3 py-2 text-xs font-semibold text-primary transition hover:bg-brand-soft">
          查看升级建议
        </button>
      </div>
    </aside>
  )
}

export default DashboardSidebar
