import { Clock } from 'lucide-react'

export function ComingSoonPage() {
  return (
    <div className="flex h-screen items-center justify-center bg-background">
      <div className="text-center">
        <Clock className="mx-auto h-12 w-12 text-muted-foreground/40" />
        <h1 className="mt-4 text-xl font-semibold text-foreground">即将上线</h1>
        <p className="mt-2 text-sm text-muted-foreground">该功能正在开发中，敬请期待</p>
      </div>
    </div>
  )
}
