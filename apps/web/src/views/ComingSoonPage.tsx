import { Clock } from 'lucide-react'

interface ComingSoonPageProps {
  title?: string
  description?: string
}

function ComingSoonPage({ title = '即将上线', description = '该功能正在紧张开发中，敬请期待...' }: ComingSoonPageProps) {
  return (
    <div className="flex min-h-screen items-center justify-center px-4">
      <div className="w-full max-w-sm text-center">
        <div className="mb-6 flex justify-center">
          <div className="relative">
            <Clock className="h-16 w-16 text-primary/40" />
            <div className="absolute -right-1 -top-1 flex h-5 w-5 items-center justify-center rounded-full bg-primary/20">
              <div className="h-2 w-2 animate-pulse rounded-full bg-primary" />
            </div>
          </div>
        </div>

        <h1 className="text-2xl font-semibold text-foreground">{title}</h1>
        <p className="mt-2 text-sm text-muted-foreground">{description}</p>

        <div className="mt-10 flex items-center justify-center gap-2">
          <img src="/logo_v1.png" alt="小翊AI" className="h-6 w-auto opacity-40" />
        </div>
      </div>
    </div>
  )
}

export { ComingSoonPage }
export default ComingSoonPage
