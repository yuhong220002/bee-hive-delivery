import { useState } from 'react'
import { ChevronDown } from 'lucide-react'
import { NavLink } from 'react-router-dom'
import { NAV_GROUPS } from '@/data/navigation'
import BrandMark from './BrandMark'

function DashboardSidebar() {
  const [collapsedGroups, setCollapsedGroups] = useState<Set<string>>(new Set())

  const toggleGroup = (title: string) => {
    setCollapsedGroups((prev) => {
      const next = new Set(prev)
      if (next.has(title)) {
        next.delete(title)
      } else {
        next.add(title)
      }
      return next
    })
  }

  return (
    <aside className="hidden w-[208px] shrink-0 flex-col overflow-hidden border-r border-border/70 bg-transparent pr-4 md:flex">
      <div className="mb-4 px-1 py-1.5">
        <BrandMark />
      </div>

      <div className="min-h-0 flex-1 space-y-4 overflow-auto pr-1">
        {NAV_GROUPS.map((group) => {
          const collapsed = collapsedGroups.has(group.title)
          return (
            <div key={group.title}>
              <button
                type="button"
                onClick={() => toggleGroup(group.title)}
                className="mb-1.5 flex w-full items-center justify-between px-2 text-[10px] font-semibold uppercase tracking-[0.16em] text-muted-foreground/70 hover:text-muted-foreground transition-colors"
              >
                <span>{group.title}</span>
                <ChevronDown className={`h-3 w-3 shrink-0 transition-transform duration-200 ${collapsed ? '-rotate-90' : ''}`} />
              </button>
              {!collapsed && (
                <div className="space-y-0.5">
                  {group.items.map((item) => {
                    const Icon = item.icon
                    return (
                      <NavLink
                        key={item.key}
                        to={item.path}
                        end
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
              )}
            </div>
          )
        })}
      </div>

    </aside>
  )
}

export default DashboardSidebar
