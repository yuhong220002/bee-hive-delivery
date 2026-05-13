import { useNavigate } from 'react-router-dom'
import { AlertCircle, Bot, Home, MessageSquare, RefreshCw } from 'lucide-react'
import type React from 'react'

type ErrorType = '404' | '403' | '500' | 'maintenance'

interface ErrorPageProps {
  type?: ErrorType
  message?: string
}

const ERROR_CONFIG: Record<ErrorType, { title: string; subtitle: string; icon: React.ReactNode }> = {
  '404': {
    title: '页面不存在',
    subtitle: '抱歉，您访问的页面不存在或已被移除',
    icon: <MessageSquare className="h-16 w-16 text-primary/40" />,
  },
  '403': {
    title: '无权限访问',
    subtitle: '抱歉，您没有访问该页面的权限',
    icon: <AlertCircle className="h-16 w-16 text-warning/60" />,
  },
  '500': {
    title: '服务器错误',
    subtitle: '抱歉，服务器遇到了异常情况',
    icon: <AlertCircle className="h-16 w-16 text-destructive/60" />,
  },
  'maintenance': {
    title: '系统维护中',
    subtitle: '抱歉，系统正在进行维护，请稍后再试',
    icon: <RefreshCw className="h-16 w-16 text-muted-foreground/60" />,
  },
}

function ErrorPage({ type = '404', message }: ErrorPageProps) {
  const navigate = useNavigate()
  const config = ERROR_CONFIG[type]

  return (
    <div className="flex min-h-screen items-center justify-center px-4">
      <div className="w-full max-w-sm text-center">
        <div className="mb-6 flex justify-center">
          {config.icon}
        </div>

        <h1 className="text-2xl font-semibold text-foreground">{config.title}</h1>
        <p className="mt-2 text-sm text-muted-foreground">{message || config.subtitle}</p>

        <div className="mt-8 flex flex-col gap-3">
          <button
            onClick={() => navigate('/')}
            className="flex items-center justify-center gap-2 rounded-lg bg-primary px-4 py-2.5 text-sm font-medium text-white hover:bg-primary/90"
          >
            <Home className="h-4 w-4" />
            返回首页
          </button>
          <button
            onClick={() => navigate(-1)}
            className="flex items-center justify-center gap-2 rounded-lg border border-border/70 bg-white px-4 py-2.5 text-sm font-medium text-foreground hover:bg-muted/50"
          >
            <RefreshCw className="h-4 w-4" />
            返回上一页
          </button>
        </div>

        <div className="mt-10 flex items-center justify-center gap-2">
          <img src="/logo_v1.png" alt="小翊AI" className="h-6 w-auto opacity-40" />
        </div>
      </div>
    </div>
  )
}

export { ErrorPage }
export type { ErrorType }
export default ErrorPage
