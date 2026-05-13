type StatCardProps = {
  label: string
  value: string | number
  delta?: string
  tone?: 'success' | 'warning'
}

function StatCard({ label, value, delta, tone }: StatCardProps) {
  return (
    <div className="rounded-xl border border-border/80 bg-white p-4">
      <p className="text-[10px] uppercase tracking-wide text-muted-foreground">{label}</p>
      <p className="mt-1 text-xl font-semibold text-foreground">{value}</p>
      {delta && (
        <p className={`mt-1 text-xs font-medium ${tone === 'success' ? 'text-success' : 'text-warning'}`}>
          {delta}
        </p>
      )}
    </div>
  )
}

export default StatCard
