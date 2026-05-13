import { useState, useRef } from 'react'
import { CheckCircle2, Eye, EyeOff, XCircle, Loader2 } from 'lucide-react'
import { Button } from '@/components/ui/button'
import { Card, CardContent } from '@/components/ui/card'
import { cn } from '@/lib/utils'
import { resolveUrl } from '@/lib/api'

const DASHBOARD_URL = import.meta.env.VITE_DASHBOARD_URL as string

export default function Trial() {
  const [step, setStep] = useState(1)
  const [form, setForm] = useState({
    phone: '',
    smsCode: '',
    inviteCode: '',
    password: '',
    confirmPassword: '',
  })
  const [fieldErrors, setFieldErrors] = useState<Record<string, string>>({})
  const [fieldSuccesses, setFieldSuccesses] = useState<Record<string, true>>({})
  // eslint-disable-next-line @typescript-eslint/no-unused-vars
  const [smsCountdown, setSmsCountdown] = useState(0)
  const [smsSent, setSmsSent] = useState(false)
  const [showPassword, setShowPassword] = useState(false)
  const [showConfirm, setShowConfirm] = useState(false)
  const [inviteChecking, setInviteChecking] = useState(false)
  const [smsChecking, setSmsChecking] = useState(false)
  const [sendingSms, setSendingSms] = useState(false)
  const [registering, setRegistering] = useState(false)
  const [apiError, setApiError] = useState('')
  const [registered, setRegistered] = useState(false)

  const inviteCodeTimeout = useRef<ReturnType<typeof setTimeout> | null>(null)
  const smsCodeTimeout = useRef<ReturnType<typeof setTimeout> | null>(null)

  // Real-time invite code validation (debounced)
  const handleInviteCodeChange = (value: string) => {
    setForm({ ...form, inviteCode: value.toUpperCase() })
    setFieldErrors(e => ({ ...e, inviteCode: '' }))
    setFieldSuccesses(s => ({ ...s, inviteCode: undefined as unknown as true }))

    if (inviteCodeTimeout.current) clearTimeout(inviteCodeTimeout.current)

    if (value.length === 6) {
      setInviteChecking(true)
      inviteCodeTimeout.current = setTimeout(async () => {
        try {
          const res = await fetch(resolveUrl('/api/auth/invite/verify'), {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ inviteCode: value.toUpperCase() }),
          })
          const data = await res.json()
          setInviteChecking(false)
          if (res.ok && data?.code === 0) {
            setFieldErrors(e => ({ ...e, inviteCode: '' }))
            setFieldSuccesses(s => ({ ...s, inviteCode: true }))
          } else {
            setFieldSuccesses(s => ({ ...s, inviteCode: undefined as unknown as true }))
            setFieldErrors(e => ({ ...e, inviteCode: data.message || '邀请码无效' }))
          }
        } catch {
          setInviteChecking(false)
          setFieldErrors(e => ({ ...e, inviteCode: '邀请码校验失败' }))
        }
      }, 400)
    } else if (value.length >= 4) {
      setFieldErrors(e => ({ ...e, inviteCode: '邀请码为6位' }))
    }
  }

  const handleSmsCodeChange = (value: string) => {
    const digits = value.replace(/\D/g, '').slice(0, 6)
    setForm({ ...form, smsCode: digits })
    setFieldErrors(e => ({ ...e, smsCode: '' }))
    setFieldSuccesses(s => ({ ...s, smsCode: undefined as unknown as true }))

    if (smsCodeTimeout.current) clearTimeout(smsCodeTimeout.current)

    if (digits.length === 6) {
      setSmsChecking(true)
      smsCodeTimeout.current = setTimeout(async () => {
        try {
          const res = await fetch(resolveUrl('/api/auth/sms/verify'), {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ phone: form.phone, code: digits }),
          })
          const data = await res.json()
          setSmsChecking(false)
          if (res.ok && data?.code === 0) {
            setFieldErrors(e => ({ ...e, smsCode: '' }))
            setFieldSuccesses(s => ({ ...s, smsCode: true }))
          } else {
            setFieldSuccesses(s => ({ ...s, smsCode: undefined as unknown as true }))
            setFieldErrors(e => ({ ...e, smsCode: data.message || '验证码不正确' }))
          }
        } catch {
          setSmsChecking(false)
          setFieldErrors(e => ({ ...e, smsCode: '验证码校验失败' }))
        }
      }, 400)
    }
  }

  const handleSendCode = async () => {
    if (sendingSms || smsCountdown > 0) return
    if (!/^1\d{10}$/.test(form.phone)) {
      setFieldErrors(e => ({ ...e, phone: '请先输入正确的11位手机号' }))
      return
    }
    setFieldErrors(e => ({ ...e, phone: '' }))
    setSendingSms(true)
    try {
      const res = await fetch(resolveUrl('/api/auth/sms/send'), {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ phone: form.phone }),
      })
      if (!res.ok) {
        const data = await res.json().catch(() => ({}))
        setFieldErrors(e => ({ ...e, phone: data.message || '发送失败，请稍后重试' }))
        return
      }
      setSmsSent(true)
      setSmsCountdown(60)
      const timer = window.setInterval(() => {
        setSmsCountdown(prev => {
          if (prev <= 1) { window.clearInterval(timer); return 0 }
          return prev - 1
        })
      }, 1000)
    } catch {
      setFieldErrors(e => ({ ...e, phone: '网络异常，请稍后重试' }))
    } finally {
      setSendingSms(false)
    }
  }

  const validateStep1 = () => {
    const e: Record<string, string> = {}
    if (!/^1\d{10}$/.test(form.phone)) e.phone = '手机号格式不正确'
    if (!smsSent) e.smsCode = '请先获取验证码'
    if (form.smsCode.length !== 6) e.smsCode = '请填写6位验证码'
    if (!fieldSuccesses.smsCode) e.smsCode = '验证码不正确'
    if (!form.inviteCode) e.inviteCode = '请填写邀请码'
    if (!fieldSuccesses.inviteCode) e.inviteCode = '邀请码无效'
    setFieldErrors(e)
    return Object.keys(e).length === 0
  }

  const validateStep2 = () => {
    const e: Record<string, string> = {}
    if (form.password.length < 6) e.password = '密码至少6位'
    if (form.password !== form.confirmPassword) e.confirmPassword = '两次密码不一致'
    setFieldErrors(e)
    return Object.keys(e).length === 0
  }

  const handleNextStep = (e: React.FormEvent) => {
    e.preventDefault()
    if (validateStep1()) {
      setStep(2)
    }
  }

  const handleRegister = async (e: React.FormEvent) => {
    e.preventDefault()
    if (!validateStep2()) return
    setRegistering(true)
    setApiError('')

    try {
      const res = await fetch(resolveUrl('/api/auth/register'), {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
          phone: form.phone,
          smsCode: form.smsCode,
          password: form.password,
          inviteCode: form.inviteCode,
        }),
      })

      if (!res.ok) {
        const data = await res.json().catch(() => ({}))
        throw new Error(data.message || `注册失败（${res.status}）`)
      }

      setRegistered(true)
      window.location.href = DASHBOARD_URL
    } catch (err) {
      setApiError(err instanceof Error ? err.message : '注册失败，请重试')
    } finally {
      setRegistering(false)
    }
  }

  if (registered) {
    return (
      <div className="min-h-screen pt-20 pb-10 bg-gradient-subtle flex items-center">
        <div className="container mx-auto px-4">
          <div className="max-w-sm mx-auto text-center animate-fade-up">
            <div className="w-14 h-14 rounded-full bg-success/10 flex items-center justify-center mx-auto mb-4">
              <CheckCircle2 className="w-7 h-7 text-success" />
            </div>
            <h1 className="text-2xl font-bold text-foreground mb-1">注册成功！</h1>
            <p className="text-xs text-muted-foreground mb-5">正在跳转至控制台…</p>
            <div className="flex items-center justify-center gap-2 text-muted-foreground">
              <Loader2 className="w-4 h-4 animate-spin" />
              <span className="text-xs">{DASHBOARD_URL}</span>
            </div>
          </div>
        </div>
      </div>
    )
  }

  return (
    <div className="min-h-screen pt-20 pb-8 bg-gradient-subtle flex items-center">
      <div className="container mx-auto px-4">
        <div className="max-w-4xl mx-auto">

          {/* Header */}
          <div className="text-center mb-5">
            <h1 className="text-2xl font-bold text-foreground mb-1">{step === 1 ? '免费试用' : '设置密码'}</h1>
            <p className="text-xs text-muted-foreground">{step === 1 ? '填写信息，立即获取专属邀请码' : '完成密码设置即可注册'}</p>
          </div>

          <Card className="border-0 shadow-elevated">
            <CardContent className="p-5">
              <div className="grid gap-6 lg:grid-cols-[minmax(0,1fr)_220px] lg:items-start">
                {/* Step 1: 基本信息 */}
                {step === 1 && (
                  <form onSubmit={handleNextStep} className="space-y-4">

                    {/* Row: 手机号 */}
                    <div>
                      <label className="block text-xs font-medium text-foreground mb-1">手机号 <span className="text-destructive">*</span></label>
                      <input
                        type="tel"
                        placeholder="请输入11位手机号"
                        maxLength={11}
                        className={cn(
                          'w-full h-9 px-3 rounded-lg border text-xs placeholder:text-muted-foreground/60 focus:outline-none focus:ring-2 focus:ring-ring transition-all',
                          fieldErrors.phone ? 'border-destructive' : 'border-input'
                        )}
                        value={form.phone}
                        onChange={(e) => { setForm({ ...form, phone: e.target.value.replace(/\D/g, '') }); setFieldErrors(e => ({ ...e, phone: '' })) }}
                      />
                      {fieldErrors.phone && <p className="text-[10px] text-destructive mt-0.5">{fieldErrors.phone}</p>}
                    </div>

                    <div>
                      <label className="block text-xs font-medium text-foreground mb-1">手机号验证码 <span className="text-destructive">*</span></label>
                      <div className="flex gap-2">
                        <div className="relative flex-1">
                          <input
                            type="text"
                            inputMode="numeric"
                            placeholder="填写验证码"
                            maxLength={6}
                            className={cn(
                              'w-full h-9 px-3 pr-8 rounded-lg border text-xs placeholder:text-muted-foreground/60 focus:outline-none focus:ring-2 focus:ring-ring transition-all',
                              fieldErrors.smsCode ? 'border-destructive' : fieldSuccesses.smsCode ? 'border-success bg-success/5' : 'border-input'
                            )}
                            value={form.smsCode}
                            onChange={(e) => handleSmsCodeChange(e.target.value)}
                          />
                          {fieldSuccesses.smsCode && (
                            <CheckCircle2 className="absolute right-2 top-1/2 -translate-y-1/2 w-3.5 h-3.5 text-success" />
                          )}
                          {smsChecking && (
                            <Loader2 className="absolute right-2 top-1/2 -translate-y-1/2 w-3.5 h-3.5 text-muted-foreground animate-spin" />
                          )}
                        </div>
                        <Button
                          type="button"
                          variant={smsSent ? 'outline' : 'gradient'}
                          className="h-9 min-w-[90px] text-xs px-2"
                          onClick={handleSendCode}
                          disabled={sendingSms || smsCountdown > 0}
                        >
                          {sendingSms ? <Loader2 className="w-3.5 h-3.5 animate-spin mx-auto" /> : smsCountdown > 0 ? `${smsCountdown}s` : '发送验证码'}
                        </Button>
                      </div>
                      {fieldErrors.smsCode && <p className="text-[10px] text-destructive mt-0.5">{fieldErrors.smsCode}</p>}
                    </div>

                    {/* 邀请码 */}
                    <div>
                      <label className="block text-xs font-medium text-foreground mb-1">邀请码 <span className="text-destructive">*</span></label>
                      <div className="relative">
                        <input
                          type="text"
                          placeholder="请输入6位邀请码"
                          maxLength={6}
                          className={cn(
                            'w-full h-9 px-3 pr-8 rounded-lg border text-xs placeholder:text-muted-foreground/60 focus:outline-none focus:ring-2 focus:ring-ring transition-all tracking-widest font-mono uppercase',
                            fieldErrors.inviteCode ? 'border-destructive' : fieldSuccesses.inviteCode ? 'border-success bg-success/5' : 'border-input'
                          )}
                          value={form.inviteCode}
                          onChange={(e) => handleInviteCodeChange(e.target.value)}
                        />
                        {inviteChecking && <Loader2 className="absolute right-2 top-1/2 -translate-y-1/2 w-3.5 h-3.5 text-muted-foreground animate-spin" />}
                        {!inviteChecking && fieldSuccesses.inviteCode && <CheckCircle2 className="absolute right-2 top-1/2 -translate-y-1/2 w-3.5 h-3.5 text-success" />}
                        {!inviteChecking && fieldErrors.inviteCode && <XCircle className="absolute right-2 top-1/2 -translate-y-1/2 w-3.5 h-3.5 text-destructive" />}
                      </div>
                      {fieldErrors.inviteCode
                        ? <p className="text-[10px] text-destructive mt-0.5">{fieldErrors.inviteCode}</p>
                        : fieldSuccesses.inviteCode
                          ? <p className="text-[10px] text-success mt-0.5">邀请码正确</p>
                          : <p className="text-[10px] text-muted-foreground/60 mt-0.5">添加客服领取：限时免费全功能</p>
                      }
                    </div>

                    {/* 提示语 */}
                    <div className="rounded-lg bg-muted/60 p-3 text-xs text-muted-foreground leading-relaxed">
                      <strong className="text-foreground">温馨提示：</strong>试用名额有限，企业微信客服将根据填写信息审核资格。通过后请在24小时内完成首次登录。
                    </div>

                    {apiError && (
                      <div className="rounded-lg bg-destructive/8 border border-destructive/20 p-3 text-xs text-destructive">
                        {apiError}
                      </div>
                    )}

                    <Button
                      type="submit"
                      variant="gradient"
                      className="w-full h-10 text-sm font-medium"
                    >
                      下一步
                    </Button>

                    <p className="text-[11px] text-center text-muted-foreground">
                      已有账号？<a href={`${DASHBOARD_URL}/login`} className="text-primary hover:underline font-medium">登录</a>
                    </p>
                  </form>
                )}

                {/* Step 2: 密码设置 */}
                {step === 2 && (
                  <form onSubmit={handleRegister} className="space-y-4">
                    <div className="rounded-lg bg-muted/60 p-3 text-xs text-muted-foreground leading-relaxed">
                      手机号 <span className="text-foreground font-medium">{form.phone}</span> 验证成功，请设置密码完成注册
                    </div>

                    {/* Row: 密码 + 确认密码 */}
                    <div className="grid grid-cols-2 gap-3">
                      <div>
                        <label className="block text-xs font-medium text-foreground mb-1">密码 <span className="text-destructive">*</span></label>
                        <div className="relative">
                          <input
                            type={showPassword ? 'text' : 'password'}
                            placeholder="至少6位"
                            className={cn(
                              'w-full h-9 px-3 pr-8 rounded-lg border text-xs placeholder:text-muted-foreground/60 focus:outline-none focus:ring-2 focus:ring-ring transition-all',
                              fieldErrors.password ? 'border-destructive' : 'border-input'
                            )}
                            value={form.password}
                            onChange={(e) => { setForm({ ...form, password: e.target.value }); setFieldErrors(e => ({ ...e, password: '' })) }}
                          />
                          <button
                            type="button"
                            className="absolute right-2 top-1/2 -translate-y-1/2 text-muted-foreground hover:text-foreground"
                            onClick={() => setShowPassword(v => !v)}
                          >
                            {showPassword ? <EyeOff className="w-3.5 h-3.5" /> : <Eye className="w-3.5 h-3.5" />}
                          </button>
                        </div>
                        {fieldErrors.password && <p className="text-[10px] text-destructive mt-0.5">{fieldErrors.password}</p>}
                      </div>
                      <div>
                        <label className="block text-xs font-medium text-foreground mb-1">确认密码 <span className="text-destructive">*</span></label>
                        <div className="relative">
                          <input
                            type={showConfirm ? 'text' : 'password'}
                            placeholder="再次输入"
                            className={cn(
                              'w-full h-9 px-3 pr-8 rounded-lg border text-xs placeholder:text-muted-foreground/60 focus:outline-none focus:ring-2 focus:ring-ring transition-all',
                              fieldErrors.confirmPassword ? 'border-destructive' : form.confirmPassword && form.password === form.confirmPassword ? 'border-success bg-success/5' : 'border-input'
                            )}
                            value={form.confirmPassword}
                            onChange={(e) => { setForm({ ...form, confirmPassword: e.target.value }); setFieldErrors(e => ({ ...e, confirmPassword: '' })) }}
                          />
                          <button
                            type="button"
                            className="absolute right-2 top-1/2 -translate-y-1/2 text-muted-foreground hover:text-foreground"
                            onClick={() => setShowConfirm(v => !v)}
                          >
                            {showConfirm ? <EyeOff className="w-3.5 h-3.5" /> : <Eye className="w-3.5 h-3.5" />}
                          </button>
                        </div>
                        {fieldErrors.confirmPassword && <p className="text-[10px] text-destructive mt-0.5">{fieldErrors.confirmPassword}</p>}
                      </div>
                    </div>

                    {apiError && (
                      <div className="rounded-lg bg-destructive/8 border border-destructive/20 p-3 text-xs text-destructive">
                        {apiError}
                      </div>
                    )}

                    <Button
                      type="submit"
                      variant="gradient"
                      className="w-full h-10 text-sm font-medium"
                      disabled={registering}
                    >
                      {registering ? (
                        <span className="flex items-center gap-2">
                          <Loader2 className="w-4 h-4 animate-spin" />
                          注册中…
                        </span>
                      ) : '注册'}
                    </Button>

                    <p className="text-[10px] text-center text-muted-foreground/60">
                      注册即表示您同意<a href="/privacy-policy" target="_blank" rel="noopener noreferrer" className="text-primary hover:underline">隐私政策</a>和<a href="/user-agreement" target="_blank" rel="noopener noreferrer" className="text-primary hover:underline">用户协议</a>
                    </p>

                    <p className="text-[11px] text-center text-muted-foreground">
                      已有账号？<a href={`${DASHBOARD_URL}/login`} className="text-primary hover:underline font-medium">登录</a>
                    </p>
                  </form>
                )}

                {/* Right QR panel */}
                <aside className="rounded-2xl border border-border/70 bg-muted/30 p-4 text-center lg:sticky lg:top-20">
                  <div className="w-full max-w-[160px] rounded-2xl bg-white p-2 mx-auto shadow-card">
                    <img src="/images/wecom-qr.png" alt="企业微信二维码" className="w-full h-auto rounded-xl" />
                  </div>
                  <h2 className="mt-3 text-sm font-semibold text-foreground">企业微信咨询</h2>
                  <p className="mt-1.5 text-xs leading-relaxed text-muted-foreground">
                    限时免费，添加企业微信领取全功能邀请码
                  </p>
                </aside>
              </div>
            </CardContent>
          </Card>
        </div>
      </div>
    </div>
  )
}
