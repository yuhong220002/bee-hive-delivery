function BrandMark() {
  return (
    <div className="flex items-center gap-2">
      <div className="flex h-9 w-9 items-center justify-center rounded-lg bg-[linear-gradient(135deg,hsl(249_100%_67%),hsl(212_100%_62%),hsl(162_100%_50%))] text-sm font-semibold text-white">
        AMK
      </div>
      <div>
        <p className="text-sm font-semibold text-foreground">爱美客 AI</p>
        <p className="text-[11px] text-muted-foreground">应用平台后台</p>
      </div>
    </div>
  )
}

export default BrandMark
