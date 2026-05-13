import type { ReactNode } from 'react'
import { cn } from '@/lib/utils'

type ModuleCardProps = {
  title: string
  description?: string
  children: ReactNode
  className?: string
  headerAction?: ReactNode
}

function ModuleCard({ title, description, children, className, headerAction }: ModuleCardProps) {
  return (
    <div className={cn('rounded-xl border border-border/80 bg-white', className)}>
      <div className="flex items-center justify-between border-b border-border/70 px-4 py-3">
        <div>
          <h3 className="text-sm font-semibold text-foreground">{title}</h3>
          {description && <p className="mt-0.5 text-xs text-muted-foreground">{description}</p>}
        </div>
        {headerAction}
      </div>
      <div className="p-4">{children}</div>
    </div>
  )
}

export default ModuleCard
