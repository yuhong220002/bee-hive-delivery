type StatRowProps = {
  items: Array<{ label: string; value: string; change?: string }>
}

function StatRow({ items }: StatRowProps) {
  return (
    <div className="grid grid-cols-4 gap-3">
      {items.map((item) => (
        <div key={item.label} className="rounded-lg border border-border/70 bg-muted/30 px-3 py-2">
          <p className="text-[11px] text-muted-foreground">{item.label}</p>
          <div className="mt-1 flex items-baseline gap-1">
            <p className="text-base font-semibold text-foreground">{item.value}</p>
            {item.change && <span className="text-[10px] text-success">{item.change}</span>}
          </div>
        </div>
      ))}
    </div>
  )
}

export default StatRow
