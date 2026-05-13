import { cn } from '@/lib/utils'

type StatusBadgeProps = {
  status: 'success' | 'warning' | 'error' | 'default'
  children: React.ReactNode
  className?: string
}

const statusStyles = {
  success: 'bg-success/12 text-success',
  warning: 'bg-warning/12 text-warning',
  error: 'bg-destructive/12 text-destructive',
  default: 'bg-muted/60 text-muted-foreground',
}

function StatusBadge({ status, children, className }: StatusBadgeProps) {
  return (
    <span className={cn('rounded-full px-2 py-0.5 text-xs font-medium', statusStyles[status], className)}>
      {children}
    </span>
  )
}

export default StatusBadge
