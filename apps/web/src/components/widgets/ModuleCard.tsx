import type { ReactNode } from 'react'

type ModuleCardProps = {
  title: string
  description: string
  chips: string[]
  children: ReactNode
}

function ModuleCard({ title, description, chips, children }: ModuleCardProps) {
  return (
    <section className="dashboard-card p-5">
      <div className="mb-4 flex flex-wrap items-start justify-between gap-3">
        <div>
          <p className="text-sm font-semibold text-foreground">{title}</p>
          <p className="mt-1 text-xs leading-5 text-muted-foreground">{description}</p>
        </div>
        <div className="flex flex-wrap gap-2">
          {chips.map((chip) => (
            <span key={chip} className="soft-chip bg-white">{chip}</span>
          ))}
        </div>
      </div>
      {children}
    </section>
  )
}

export default ModuleCard
