import { useEffect, useState } from 'react'
import { Navigate, useLocation, useNavigate, useSearchParams } from 'react-router-dom'
import { Eye, EyeOff, Lock, Mail } from 'lucide-react'
import { AuthError, isAuthenticated, loginWithPassword, persistAuthSession } from '@/lib/auth'

type LoginLocationState = {
  from?: string
}

function LoginPage() {
  const navigate = useNavigate()
  const location = useLocation()
  const [searchParams, setSearchParams] = useSearchParams()
  const [account, setAccount] = useState('')
  const [password, setPassword] = useState('')
  const [showPassword, setShowPassword] = useState(false)
  const [rememberMe, setRememberMe] = useState(false)
  const [isLoading, setIsLoading] = useState(false)
  const [errorMessage, setErrorMessage] = useState('')

  useEffect(() => {
    if (searchParams.get('kicked') !== '1') {
      return
    }

    setErrorMessage('您的账号已在其他设备登录，请重新登录')

    const nextSearchParams = new URLSearchParams(searchParams)
    nextSearchParams.delete('kicked')
    setSearchParams(nextSearchParams, { replace: true })
  }, [searchParams, setSearchParams])

  if (isAuthenticated()) {
    return <Navigate to="/" replace />
  }

  const locationState = location.state as LoginLocationState | null
  const redirectTo = locationState?.from && locationState.from !== '/login' ? locationState.from : '/'

  const handleSubmit = async (event: React.FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    setErrorMessage('')
    setIsLoading(true)

    try {
      const session = await loginWithPassword(account.trim(), password)
      persistAuthSession(session, rememberMe)
      navigate(redirectTo, { replace: true })
    } catch (error) {
      if (error instanceof AuthError) {
        setErrorMessage(error.message)
      } else {
        setErrorMessage('登录失败，请检查网络或稍后重试')
      }
    } finally {
      setIsLoading(false)
    }
  }

  return (
    <div className="flex min-h-screen items-center justify-center px-4">
      <div className="w-full max-w-sm">
        <div className="rounded-2xl border border-border/80 bg-white p-8 shadow-card">
          <div className="mb-8 flex flex-col items-center">
            <img src="/logo_v1.png" alt="小翊AI" className="h-12 w-auto" />
          </div>

          <form onSubmit={handleSubmit} className="space-y-4">
            <div className="space-y-1.5">
              <label className="text-xs font-medium text-muted-foreground">账号 / 邮箱 / 手机号</label>
              <div className="relative">
                <Mail className="absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-muted-foreground" />
                <input
                  type="text"
                  value={account}
                  onChange={(event) => {
                    setAccount(event.target.value)
                    if (errorMessage) {
                      setErrorMessage('')
                    }
                  }}
                  placeholder="请输入账号、邮箱或手机号"
                  className="w-full rounded-lg border border-border/70 bg-muted/30 py-2.5 pl-10 pr-3 text-sm focus:border-primary focus:bg-white focus:outline-none focus:ring-1 focus:ring-primary"
                  autoComplete="username"
                />
              </div>
            </div>

            <div className="space-y-1.5">
              <label className="text-xs font-medium text-muted-foreground">密码</label>
              <div className="relative">
                <Lock className="absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-muted-foreground" />
                <input
                  type={showPassword ? 'text' : 'password'}
                  value={password}
                  onChange={(event) => {
                    setPassword(event.target.value)
                    if (errorMessage) {
                      setErrorMessage('')
                    }
                  }}
                  placeholder="请输入密码"
                  className="w-full rounded-lg border border-border/70 bg-muted/30 py-2.5 pl-10 pr-10 text-sm focus:border-primary focus:bg-white focus:outline-none focus:ring-1 focus:ring-primary"
                  autoComplete="current-password"
                />
                <button
                  type="button"
                  onClick={() => setShowPassword((current) => !current)}
                  className="absolute right-3 top-1/2 -translate-y-1/2 text-muted-foreground hover:text-foreground"
                >
                  {showPassword ? <EyeOff className="h-4 w-4" /> : <Eye className="h-4 w-4" />}
                </button>
              </div>
            </div>

            <div className="flex items-center justify-between">
              <label className="flex items-center gap-1.5">
                <input
                  type="checkbox"
                  checked={rememberMe}
                  onChange={(event) => setRememberMe(event.target.checked)}
                  className="h-3.5 w-3.5 rounded border-border/70 text-primary focus:ring-primary"
                />
                <span className="text-xs text-muted-foreground">记住登录状态</span>
              </label>
              <button
                type="button"
                onClick={() => navigate('/forgot-password')}
                className="text-xs text-primary hover:text-primary/80"
              >
                忘记密码？
              </button>
            </div>

            {errorMessage ? (
              <div className="rounded-lg border border-destructive/20 bg-destructive/5 px-3 py-2 text-xs text-destructive">
                {errorMessage}
              </div>
            ) : null}

            <button
              type="submit"
              disabled={isLoading || !account || !password}
              className="w-full rounded-lg bg-primary py-2.5 text-sm font-medium text-white shadow-sm hover:bg-primary/90 disabled:cursor-not-allowed disabled:opacity-50"
            >
              {isLoading ? '登录中...' : '登录'}
            </button>
          </form>
        </div>

        <p className="mt-6 text-center text-[10px] text-muted-foreground">
          登录即表示同意 <a href="/user-agreement" target="_blank" rel="noopener noreferrer" className="text-primary hover:underline">《用户协议》</a> 和 <a href="/privacy-policy" target="_blank" rel="noopener noreferrer" className="text-primary hover:underline">《隐私政策》</a>
        </p>
      </div>
    </div>
  )
}

export default LoginPage
