import type { LucideIcon } from 'lucide-react'

type EmptyHintProps = {
  icon?: LucideIcon
  title?: string
  description?: string
}

function EmptyHint({ icon: Icon, title = '暂无数据', description }: EmptyHintProps) {
  return (
    <div className="flex flex-col items-center justify-center py-12 text-center">
      {Icon && <Icon className="h-10 w-10 text-muted-foreground/40" />}
      {title && <p className="mt-2 text-sm font-medium text-muted-foreground">{title}</p>}
      {description && <p className="mt-1 text-xs text-muted-foreground">{description}</p>}
    </div>
  )
}

export default EmptyHint
