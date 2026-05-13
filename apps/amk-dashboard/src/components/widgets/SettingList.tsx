type SettingListProps = {
  items: [string, string][]
}

function SettingList({ items }: SettingListProps) {
  return (
    <div className="space-y-3">
      {items.map(([label, value]) => (
        <div key={label} className="rounded-xl border border-border/80 bg-muted/50 p-4">
          <p className="text-xs font-medium uppercase tracking-[0.12em] text-muted-foreground">{label}</p>
          <p className="mt-2 text-sm leading-6 text-foreground">{value}</p>
        </div>
      ))}
    </div>
  )
}

export default SettingList
