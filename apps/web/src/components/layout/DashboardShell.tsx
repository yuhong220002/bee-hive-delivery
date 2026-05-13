import { useMemo } from 'react'
import { Outlet, useLocation } from 'react-router-dom'
import DashboardHeader from '@/components/layout/DashboardHeader'
import DashboardSidebar from '@/components/layout/DashboardSidebar'
import { findNavItemByPath } from '@/data/navigation'

function DashboardShell() {
  const location = useLocation()
  const activeItem = useMemo(() => findNavItemByPath(location.pathname), [location.pathname])

  return (
    <div className="h-screen overflow-hidden bg-dashboard-shell px-3 py-3 xl:px-5 xl:py-5">
      <div className="mx-auto flex h-[calc(100vh-1.5rem)] max-w-[1560px] gap-3 xl:gap-5">
        <DashboardSidebar />

        <main className="flex min-w-0 min-h-0 flex-1 flex-col rounded-xl border border-border/70 bg-white p-4 xl:p-5">
          <DashboardHeader activeItem={activeItem} />

          <div className="min-h-0 flex-1 overflow-auto pr-1">
            <Outlet />
          </div>
        </main>
      </div>
    </div>
  )
}

export default DashboardShell
