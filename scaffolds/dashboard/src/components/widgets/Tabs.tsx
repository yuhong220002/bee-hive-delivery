import type { ReactNode } from 'react'

export type TabItem = {
  key: string
  label: string
  icon?: ReactNode
}

type TabsProps = {
  items: TabItem[]
  activeKey: string
  onChange: (key: string) => void
}

function Tabs({ items, activeKey, onChange }: TabsProps) {
  return (
    <div className="border-b border-border/70">
      <div className="flex gap-1">
        {items.map((tab) => {
          const isActive = activeKey === tab.key
          return (
            <button
              key={tab.key}
              type="button"
              onClick={() => onChange(tab.key)}
              className={`relative flex items-center gap-1.5 px-4 py-2.5 text-sm font-medium transition whitespace-nowrap ${
                isActive ? 'text-primary' : 'text-muted-foreground hover:text-foreground'
              }`}
            >
              {tab.icon && <span className={isActive ? 'text-primary' : 'text-muted-foreground'}>{tab.icon}</span>}
              {tab.label}
              {isActive && <div className="absolute bottom-0 left-0 right-0 h-0.5 bg-primary" />}
            </button>
          )
        })}
      </div>
    </div>
  )
}

export default Tabs
