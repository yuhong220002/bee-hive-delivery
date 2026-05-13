import { useState, useEffect, useRef } from 'react'
import { Link } from 'react-router-dom'
import { ArrowRight, ChevronDown, ChevronUp, Gauge, Clock3, TrendingDown, Zap, CheckCircle2, X, Quote } from 'lucide-react'
import { Button } from '@/components/ui/button'
import { Card, CardContent } from '@/components/ui/card'
import CostCalculator from '@/components/CostCalculator'
import { SELLING_POINTS, TRIAL_STEPS, CASE_PREVIEWS, FAQS } from '@/data/content'

function AnimatedNumber({ target, suffix, trigger }: { target: number; suffix: string; trigger: boolean }) {
  const [val, setVal] = useState(0)

  useEffect(() => {
    if (!trigger) return
    let start = 0
    const steps = 40
    const inc = target / steps
    const id = setInterval(() => {
      start++
      setVal(Math.min(Math.round(inc * start), target))
      if (start >= steps) clearInterval(id)
    }, 25)
    return () => clearInterval(id)
  }, [trigger, target])

  return <span>{val}{suffix}</span>
}

function useInView(threshold = 0.3) {
  const ref = useRef<HTMLDivElement>(null)
  const [inView, setInView] = useState(false)

  useEffect(() => {
    const el = ref.current
    if (!el) return
    const obs = new IntersectionObserver(([e]) => {
      if (e.isIntersecting) setInView(true)
    }, { threshold })
    obs.observe(el)
    return () => obs.disconnect()
  }, [threshold])

  return { ref, inView }
}

export default function Home() {
  const [openFaq, setOpenFaq] = useState<number | null>(null)
  const [caseModal, setCaseModal] = useState<number | null>(null)
  const selling = useInView(0.2)
  const sellingIcons = [TrendingDown, Clock3, Gauge, Zap]

  return (
    <div>
      <section className="relative min-h-[92vh] flex items-center overflow-hidden">
        <div className="absolute inset-0 bg-gradient-subtle" />
        <div className="absolute inset-x-0 top-[-12rem] h-[28rem] bg-[radial-gradient(circle_at_top,_hsl(var(--primary)/0.24),_transparent_58%)]" />
        <div className="absolute left-[-8rem] bottom-[-6rem] h-[22rem] w-[22rem] rounded-full bg-[radial-gradient(circle,_hsl(var(--secondary)/0.22),_transparent_65%)] blur-3xl" />
        <div className="absolute right-[-8rem] top-[18%] h-[20rem] w-[20rem] rounded-full bg-[radial-gradient(circle,_hsl(var(--primary-glow)/0.18),_transparent_68%)] blur-3xl" />

        <div className="relative container mx-auto px-4 md:px-8 py-32 text-center">
          <div className="max-w-3xl mx-auto">
            <div className="inline-flex items-center gap-2 px-4 py-1.5 rounded-full bg-card/80 border border-border shadow-sm mb-8 animate-fade-up">
              <span className="w-2 h-2 rounded-full bg-success animate-pulse-soft" />
              <span className="text-sm text-muted-foreground">美妆私域运营AI解决方案</span>
            </div>

            <h1 className="text-display text-foreground mb-6 animate-fade-up" style={{ animationDelay: '0.1s' }}>
              让AI帮你
              <br />
              <span className="text-gradient-primary">
                24小时守护每一位客户
              </span>
            </h1>

            <p className="text-body-lg text-muted-foreground mb-10 max-w-xl mx-auto animate-fade-up" style={{ animationDelay: '0.2s' }}>
              告别夜间丢客、人力成本高、效率低三大痛点
              <br />
              5分钟接入，立省70%人力成本
            </p>

            <div className="flex flex-col sm:flex-row items-center justify-center gap-4 animate-fade-up" style={{ animationDelay: '0.3s' }}>
              <Link to="/trial">
                <Button variant="gradient" size="xl" className="gap-2 min-w-[180px]">
                  免费试用 <ArrowRight className="w-4 h-4" />
                </Button>
              </Link>
              <Link to="/features">
                <Button variant="outline" size="xl" className="min-w-[180px] bg-card/70 backdrop-blur-sm">
                  了解更多
                </Button>
              </Link>
            </div>
          </div>
        </div>

        <div className="absolute bottom-8 left-1/2 -translate-x-1/2 animate-float">
          <ChevronDown className="w-6 h-6 text-muted-foreground/40" />
        </div>
      </section>

      <section ref={selling.ref} className="py-20 bg-gradient-subtle">
        <div className="container mx-auto px-4 md:px-8">
          <div className="text-center mb-12">
            <h2 className="text-h1 text-foreground mb-3">数据说话，效果看得见</h2>
            <p className="text-body-lg text-muted-foreground">内测商家真实数据，持续提升中</p>
          </div>

          <div className="grid grid-cols-2 lg:grid-cols-4 gap-4 md:gap-6">
            {SELLING_POINTS.map((sp, i) => {
              const Icon = sellingIcons[i]
              return (
                <Card key={i} className="text-center border border-border/70 hover:shadow-elevated hover:-translate-y-1">
                  <CardContent className="p-6 md:p-8">
                    <div className="w-12 h-12 rounded-xl bg-primary/8 flex items-center justify-center mx-auto mb-4">
                      <Icon className="w-6 h-6 text-primary" />
                    </div>
                    <p className="text-3xl md:text-4xl font-bold text-foreground mb-1">
                      <AnimatedNumber target={sp.number} suffix={sp.suffix} trigger={selling.inView} />
                    </p>
                    <p className="text-sm font-semibold text-foreground mb-1">{sp.label}</p>
                    <p className="text-xs text-muted-foreground">{sp.desc}</p>
                  </CardContent>
                </Card>
              )
            })}
          </div>
          <p className="text-center text-xs text-muted-foreground/60 mt-6">* 以上为内测数据，仅供参考</p>
        </div>
      </section>

      <section className="py-20">
        <div className="container mx-auto px-4 md:px-8">
          <div className="text-center mb-12">
            <h2 className="text-h1 text-foreground mb-3">三步开启智能运营</h2>
            <p className="text-body-lg text-muted-foreground">极简流程，5 分钟即可上手</p>
          </div>

          <div className="grid grid-cols-1 md:grid-cols-3 gap-6 max-w-4xl mx-auto">
            {TRIAL_STEPS.map((step, i) => (
              <div key={i} className="relative text-center group">
                {i < TRIAL_STEPS.length - 1 && (
                  <div className="hidden md:block absolute top-10 left-[60%] w-[80%] h-0.5 bg-border" />
                )}
                <div className="relative z-10">
                  <div className="w-16 h-16 rounded-2xl bg-gradient-primary text-primary-foreground flex items-center justify-center mx-auto mb-4 text-h3 shadow-sm group-hover:shadow-glow-primary transition-shadow duration-300">
                    {step.step}
                  </div>
                  <h3 className="text-h3 text-foreground mb-2">{step.title}</h3>
                  <p className="text-sm text-muted-foreground">{step.desc}</p>
                </div>
              </div>
            ))}
          </div>

          <div className="text-center mt-10">
            <Link to="/trial">
              <Button variant="gradient" size="lg" className="gap-2">
                立即申请试用 <ArrowRight className="w-4 h-4" />
              </Button>
            </Link>
          </div>
        </div>
      </section>

      <section className="py-20 bg-gradient-subtle">
        <div className="container mx-auto px-4 md:px-8">
          <div className="text-center mb-12">
            <h2 className="text-h1 text-foreground mb-3">客户成功故事</h2>
            <p className="text-body-lg text-muted-foreground">真实案例，真实效果</p>
          </div>

          <div className="grid grid-cols-1 md:grid-cols-3 gap-6">
            {CASE_PREVIEWS.map((c) => (
              <Card key={c.id} className="border border-border/70 hover:shadow-elevated hover:-translate-y-1 overflow-hidden group">
                <CardContent className="p-0">
                  <div className="p-6">
                    <span className="inline-block px-3 py-1 rounded-full text-xs font-medium bg-primary/8 text-primary mb-4">{c.tag}</span>
                    <h3 className="text-lg font-semibold text-foreground mb-2">{c.name}</h3>
                    <p className="text-sm text-secondary mb-3">痛点：{c.painPoint}</p>
                    <p className="text-sm text-success font-medium mb-4">{c.result}</p>
                    <Button variant="ghost" size="sm" className="gap-1 text-primary hover:text-primary" onClick={() => setCaseModal(c.id)}>
                      查看详情 <ArrowRight className="w-3.5 h-3.5" />
                    </Button>
                  </div>
                </CardContent>
              </Card>
            ))}
          </div>
          <p className="text-center text-xs text-muted-foreground/60 mt-6">* 以上为内测数据，仅供参考</p>
        </div>
      </section>

      <CostCalculator />

      <section className="py-20">
        <div className="container mx-auto px-4 md:px-8">
          <div className="text-center mb-12">
            <h2 className="text-h1 text-foreground mb-3">常见问题</h2>
            <p className="text-body-lg text-muted-foreground">解答您的疑虑</p>
          </div>

          <div className="max-w-2xl mx-auto space-y-3">
            {FAQS.map((faq, i) => (
              <div key={i} className="border border-border rounded-xl overflow-hidden bg-card">
                <button
                  className="w-full flex items-center justify-between p-5 text-left hover:bg-accent/50 transition-colors"
                  onClick={() => setOpenFaq(openFaq === i ? null : i)}
                >
                  <span className="text-sm font-medium text-foreground pr-4">{faq.q}</span>
                  {openFaq === i ? <ChevronUp className="w-4 h-4 text-muted-foreground shrink-0" /> : <ChevronDown className="w-4 h-4 text-muted-foreground shrink-0" />}
                </button>
                {openFaq === i && (
                  <div className="px-5 pb-5 animate-fade-in">
                    <p className="text-sm text-muted-foreground leading-relaxed">{faq.a}</p>
                  </div>
                )}
              </div>
            ))}
          </div>
        </div>
      </section>

      {caseModal !== null && (() => {
        const c = CASE_PREVIEWS.find((x) => x.id === caseModal)
        if (!c) return null
        return (
          <div className="fixed inset-0 bg-foreground/50 backdrop-blur-sm z-50 flex items-center justify-center p-4 animate-fade-in" onClick={() => setCaseModal(null)}>
            <div className="bg-card rounded-2xl shadow-elevated max-w-lg w-full max-h-[85vh] overflow-y-auto" onClick={(e) => e.stopPropagation()}>
              <div className="flex items-center justify-between p-6 border-b border-border">
                <div>
                  <span className="inline-block px-3 py-1 rounded-full text-xs font-medium bg-primary/5 text-primary mb-2">{c.tag}</span>
                  <h3 className="text-lg font-semibold text-foreground">{c.name}</h3>
                </div>
                <button onClick={() => setCaseModal(null)} className="text-muted-foreground hover:text-foreground transition-colors"><X className="w-5 h-5" /></button>
              </div>
              <div className="p-6 space-y-6">
                <div>
                  <h4 className="text-sm font-semibold text-foreground mb-2">商家背景</h4>
                  <p className="text-sm text-muted-foreground">{c.detail.background}</p>
                </div>
                <div>
                  <h4 className="text-sm font-semibold text-foreground mb-3">使用过程</h4>
                  <div className="space-y-2">
                    {c.detail.process.map((p, i) => (
                      <div key={i} className="flex items-start gap-3">
                        <CheckCircle2 className="w-4 h-4 text-success mt-0.5 shrink-0" />
                        <span className="text-sm text-muted-foreground">{p}</span>
                      </div>
                    ))}
                  </div>
                </div>
                <div>
                  <h4 className="text-sm font-semibold text-foreground mb-3">效果数据</h4>
                  <div className="grid grid-cols-2 gap-3">
                    {c.detail.metrics.map((m, i) => (
                      <div key={i} className="p-3 rounded-lg bg-success/5 border border-success/10">
                        <p className="text-xs text-muted-foreground mb-0.5">{m.label}</p>
                        <p className="text-sm font-bold text-success">{m.value}</p>
                      </div>
                    ))}
                  </div>
                </div>
                <div className="bg-muted/50 rounded-xl p-4">
                  <Quote className="w-5 h-5 text-primary/30 mb-2" />
                  <p className="text-sm text-foreground italic mb-2">"{c.detail.quote}"</p>
                  <p className="text-xs text-muted-foreground">—— {c.detail.author}</p>
                </div>
              </div>
            </div>
          </div>
        )
      })()}
    </div>
  )
}
