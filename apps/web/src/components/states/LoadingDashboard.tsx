function LoadingBlock({ className }: { className: string }) {
  return <div className={`animate-pulse rounded-xl bg-[linear-gradient(135deg,hsl(249_100%_67%_/_0.08),hsl(212_100%_62%_/_0.12),hsl(162_100%_50%_/_0.08))] ${className}`} />
}

function LoadingDashboard() {
  return (
    <>
      <section className="mb-5 grid gap-4 xl:grid-cols-[1.55fr_0.95fr]">
        <div className="dashboard-card p-5">
          <div className="grid gap-3 md:grid-cols-2 xl:grid-cols-4">
            {Array.from({ length: 4 }).map((_, idx) => (
              <LoadingBlock key={idx} className="h-28 rounded-xl" />
            ))}
          </div>
          <LoadingBlock className="mt-5 h-[320px] rounded-xl" />
        </div>
        <div className="space-y-4">
          <LoadingBlock className="h-[220px] rounded-xl" />
          <LoadingBlock className="h-[220px] rounded-xl" />
        </div>
      </section>

      <section className="grid gap-4 xl:grid-cols-[1.1fr_1fr]">
        <LoadingBlock className="h-[360px] rounded-xl" />
        <LoadingBlock className="h-[360px] rounded-xl" />
      </section>
    </>
  )
}

export default LoadingDashboard
