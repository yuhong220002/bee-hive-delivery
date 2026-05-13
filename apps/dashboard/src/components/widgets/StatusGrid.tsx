type StatusGridProps = {
  items: [string, string][]
}

function StatusGrid({ items }: StatusGridProps) {
  return (
    <div className="grid gap-3 sm:grid-cols-2">
      {items.map(([label, value]) => (
        <div key={label} className="rounded-xl border border-border/80 bg-muted/50 p-4">
          <p className="text-xs text-muted-foreground">{label}</p>
          <p className="mt-2 text-xl font-semibold text-foreground">{value}</p>
        </div>
      ))}
    </div>
  )
}

export default StatusGrid
