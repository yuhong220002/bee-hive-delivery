import { NavLink } from 'react-router-dom'
import { cn } from '@/lib/utils'
import { NAV_GROUPS } from '@/data/navigation'

function DashboardSidebar() {
  return (
    <aside className="flex h-full w-[220px] shrink-0 flex-col border-r border-border/70 bg-white">
      <div className="flex h-14 items-center border-b border-border/70 px-4">
        <span className="text-base font-semibold text-foreground">Dashboard</span>
      </div>
      <nav className="flex-1 overflow-auto p-3">
        {NAV_GROUPS.map((group) => (
          <div key={group.title} className="mb-4">
            <p className="mb-1.5 px-2 text-[10px] font-medium uppercase tracking-wide text-muted-foreground">
              {group.title}
            </p>
            {group.items.map((item) => (
              <NavLink
                key={item.key}
                to={item.path}
                className={({ isActive }) =>
                  cn(
                    'flex items-center gap-2 rounded-lg px-2 py-2 text-sm transition',
                    isActive ? 'bg-primary/10 text-primary' : 'text-muted-foreground hover:bg-muted/60 hover:text-foreground'
                  )
                }
              >
                <item.icon className="h-4 w-4" />
                {item.label}
              </NavLink>
            ))}
          </div>
        ))}
      </nav>
    </aside>
  )
}

export default DashboardSidebar
