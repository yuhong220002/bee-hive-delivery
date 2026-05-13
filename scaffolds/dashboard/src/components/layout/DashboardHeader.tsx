import { Bell, Search, User } from 'lucide-react'

function DashboardHeader() {
  return (
    <header className="flex h-14 items-center justify-between border-b border-border/70 bg-white px-4">
      <div className="flex items-center gap-2 rounded-md border border-border/70 bg-muted/30 px-3 py-1.5">
        <Search className="h-4 w-4 text-muted-foreground" />
        <input
          type="text"
          placeholder="搜索..."
          className="w-48 bg-transparent text-sm text-foreground placeholder:text-muted-foreground focus:outline-none"
        />
      </div>
      <div className="flex items-center gap-3">
        <button type="button" className="flex h-8 w-8 items-center justify-center rounded-full hover:bg-muted">
          <Bell className="h-4 w-4 text-muted-foreground" />
        </button>
        <button type="button" className="flex h-8 w-8 items-center justify-center rounded-full hover:bg-muted">
          <User className="h-4 w-4 text-muted-foreground" />
        </button>
      </div>
    </header>
  )
}

export default DashboardHeader
