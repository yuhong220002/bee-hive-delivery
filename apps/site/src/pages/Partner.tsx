import { useState } from 'react'
import { Coins, Shield, GraduationCap, MapPin, ArrowRight, CheckCircle2 } from 'lucide-react'
import { Button } from '@/components/ui/button'
import { Card, CardContent } from '@/components/ui/card'
import { cn } from '@/lib/utils'
import { resolveUrl } from '@/lib/api'

const BENEFITS = [
  { icon: Coins, title: '高额返佣', desc: '最高30%佣金比例，多推多得' },
  { icon: Shield, title: '官方支持', desc: '提供全套营销素材和销售话术' },
  { icon: GraduationCap, title: '培训赋能', desc: '定期产品培训和行业分享' },
  { icon: MapPin, title: '区域保护', desc: '独家区域代理权保障' },
]

const PROCESS = [
  { step: 1, title: '提交申请', desc: '填写分销合作申请表' },
  { step: 2, title: '资质审核', desc: '1-3个工作日审核' },
  { step: 3, title: '签约培训', desc: '签订合作协议，参加培训' },
  { step: 4, title: '正式推广', desc: '获取推广素材，开始赚佣金' },
]

export default function Partner() {
  const [form, setForm] = useState({ company: '', contact: '', phone: '', resource: '' })
  const [errors, setErrors] = useState<Record<string, string>>({})
  const [submitted, setSubmitted] = useState(false)
  const [submitting, setSubmitting] = useState(false)
  const [apiError, setApiError] = useState('')

  const validate = () => {
    const e: Record<string, string> = {}
    if (!form.company.trim()) e.company = '请输入公司名称'
    if (!form.contact.trim()) e.contact = '请输入联系人'
    if (!/^1[3-9]\d{9}$/.test(form.phone)) e.phone = '请输入正确手机号'
    setErrors(e)
    return Object.keys(e).length === 0
  }

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault()
    if (!validate()) return
    setSubmitting(true)
    setApiError('')
    try {
      const resp = await fetch(resolveUrl('/api/auth/partner/apply'), {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(form),
      })

      if (!resp.ok) {
        const data = await resp.json().catch(() => ({}))
        throw new Error(data.message || `提交失败（${resp.status}）`)
      }

      setSubmitted(true)
    } catch (error) {
      setApiError(error instanceof Error ? error.message : '提交失败，请稍后重试')
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <div className="pt-24 pb-16">
      {/* Hero */}
      <section className="py-16 bg-gradient-subtle">
        <div className="container mx-auto px-4 md:px-8 text-center">
          <h1 className="text-h1 text-foreground mb-3">分销合作</h1>
          <p className="text-body-lg text-muted-foreground max-w-xl mx-auto">
            携手小翊AI，共享美妆私域运营万亿市场
          </p>
        </div>
      </section>

      {/* Benefits */}
      <section className="py-16">
        <div className="container mx-auto px-4 md:px-8">
          <h2 className="text-h2 text-foreground text-center mb-10">合作优势</h2>
          <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-6 max-w-4xl mx-auto">
            {BENEFITS.map((b, i) => {
              const Icon = b.icon
              return (
                <Card key={i} className="border-0 shadow-card text-center hover:shadow-elevated transition-all duration-300 hover:-translate-y-1">
                  <CardContent className="p-6">
                    <div className="w-12 h-12 rounded-xl bg-primary/5 flex items-center justify-center mx-auto mb-4">
                      <Icon className="w-6 h-6 text-primary" />
                    </div>
                    <h3 className="text-base font-semibold text-foreground mb-1">{b.title}</h3>
                    <p className="text-sm text-muted-foreground">{b.desc}</p>
                  </CardContent>
                </Card>
              )
            })}
          </div>
        </div>
      </section>

      {/* Process */}
      <section className="py-16 bg-gradient-subtle">
        <div className="container mx-auto px-4 md:px-8">
          <h2 className="text-h2 text-foreground text-center mb-10">合作流程</h2>
          <div className="grid grid-cols-2 lg:grid-cols-4 gap-6 max-w-3xl mx-auto">
            {PROCESS.map((p, i) => (
              <div key={i} className="relative text-center">
                {i < PROCESS.length - 1 && (
                  <div className="hidden lg:block absolute top-6 left-[60%] w-[80%] h-0.5 bg-border" />
                )}
                <div className="relative z-10">
                  <div className="w-12 h-12 rounded-full bg-gradient-primary text-primary-foreground flex items-center justify-center mx-auto mb-3 text-lg font-bold">
                    {p.step}
                  </div>
                  <h3 className="text-sm font-semibold text-foreground mb-1">{p.title}</h3>
                  <p className="text-xs text-muted-foreground">{p.desc}</p>
                </div>
              </div>
            ))}
          </div>
        </div>
      </section>

      {/* Application Form */}
      <section className="py-20">
        <div className="container mx-auto px-4 md:px-8">
          <div className="max-w-md mx-auto">
            <h2 className="text-h2 text-foreground text-center mb-8">申请成为分销伙伴</h2>

            {submitted ? (
              <Card className="border-0 shadow-elevated text-center animate-fade-up">
                <CardContent className="p-8">
                  <div className="w-16 h-16 rounded-full bg-success/10 flex items-center justify-center mx-auto mb-4">
                    <CheckCircle2 className="w-8 h-8 text-success" />
                  </div>
                  <h3 className="text-h3 text-foreground mb-2">申请已提交</h3>
                  <p className="text-sm text-muted-foreground">我们会在1-3个工作日内与您联系，请保持手机畅通。</p>
                </CardContent>
              </Card>
            ) : (
              <Card className="border-0 shadow-elevated">
                <CardContent className="p-6 md:p-8">
                  <form onSubmit={handleSubmit} className="space-y-5">
                    <div>
                      <label className="block text-sm font-medium text-foreground mb-1.5">公司名称 <span className="text-destructive">*</span></label>
                      <input
                        type="text"
                        placeholder="请输入公司名称"
                        className={cn('w-full h-11 px-4 rounded-lg border text-sm placeholder:text-muted-foreground focus:outline-none focus:ring-2 focus:ring-ring transition-all', errors.company ? 'border-destructive' : 'border-input')}
                        value={form.company}
                        onChange={(e) => { setForm({ ...form, company: e.target.value }); setErrors({ ...errors, company: '' }) }}
                      />
                      {errors.company && <p className="text-xs text-destructive mt-1">{errors.company}</p>}
                    </div>
                    <div>
                      <label className="block text-sm font-medium text-foreground mb-1.5">联系人 <span className="text-destructive">*</span></label>
                      <input
                        type="text"
                        placeholder="请输入联系人姓名"
                        className={cn('w-full h-11 px-4 rounded-lg border text-sm placeholder:text-muted-foreground focus:outline-none focus:ring-2 focus:ring-ring transition-all', errors.contact ? 'border-destructive' : 'border-input')}
                        value={form.contact}
                        onChange={(e) => { setForm({ ...form, contact: e.target.value }); setErrors({ ...errors, contact: '' }) }}
                      />
                      {errors.contact && <p className="text-xs text-destructive mt-1">{errors.contact}</p>}
                    </div>
                    <div>
                      <label className="block text-sm font-medium text-foreground mb-1.5">手机号 <span className="text-destructive">*</span></label>
                      <input
                        type="tel"
                        placeholder="请输入11位手机号"
                        maxLength={11}
                        className={cn('w-full h-11 px-4 rounded-lg border text-sm placeholder:text-muted-foreground focus:outline-none focus:ring-2 focus:ring-ring transition-all', errors.phone ? 'border-destructive' : 'border-input')}
                        value={form.phone}
                        onChange={(e) => { setForm({ ...form, phone: e.target.value.replace(/\D/g, '') }); setErrors({ ...errors, phone: '' }) }}
                      />
                      {errors.phone && <p className="text-xs text-destructive mt-1">{errors.phone}</p>}
                    </div>
                    <div>
                      <label className="block text-sm font-medium text-foreground mb-1.5">现有渠道资源描述</label>
                      <textarea
                        placeholder="请简要描述您的渠道资源和优势..."
                        rows={3}
                        className="w-full px-4 py-3 rounded-lg border border-input text-sm placeholder:text-muted-foreground focus:outline-none focus:ring-2 focus:ring-ring transition-all resize-none"
                        value={form.resource}
                        onChange={(e) => setForm({ ...form, resource: e.target.value })}
                      />
                    </div>
                    <Button type="submit" variant="gradient" size="xl" className="w-full" disabled={submitting}>
                      {submitting ? '提交中…' : '提交申请'}
                    </Button>
                    {apiError && <p className="text-xs text-destructive">{apiError}</p>}
                  </form>
                </CardContent>
              </Card>
            )}
          </div>
        </div>
      </section>
    </div>
  )
}
