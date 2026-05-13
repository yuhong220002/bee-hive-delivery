import { Link } from 'react-router-dom'
import { Bot, Users, BarChart3, Zap, ArrowRight, CheckCircle2 } from 'lucide-react'
import { Button } from '@/components/ui/button'
import { Card, CardContent } from '@/components/ui/card'
import { FEATURES_DATA } from '@/data/content'

const ICONS = { bot: Bot, users: Users, chart: BarChart3, zap: Zap }

export default function Features() {
  return (
    <div className="pt-24 pb-16">
      {/* Hero */}
      <section className="py-16 bg-gradient-subtle">
        <div className="container mx-auto px-4 md:px-8 text-center">
          <h1 className="text-h1 text-foreground mb-3">功能介绍</h1>
          <p className="text-body-lg text-muted-foreground max-w-xl mx-auto">
            四大核心功能模块，全方位覆盖私域运营需求
          </p>
        </div>
      </section>

      {/* Features */}
      <section className="py-20">
        <div className="container mx-auto px-4 md:px-8">
          <div className="space-y-24">
            {FEATURES_DATA.map((feat, i) => {
              const Icon = ICONS[feat.icon]
              const isReversed = i % 2 === 1
              return (
                <div key={i} className={`flex flex-col ${isReversed ? 'lg:flex-row-reverse' : 'lg:flex-row'} items-center gap-12 lg:gap-16`}>
                  {/* Visual */}
                  <div className="flex-1 w-full">
                    <div className="relative">
                      <div className={`w-full aspect-[4/3] rounded-2xl ${i === 0 ? 'bg-gradient-primary' : i === 1 ? 'bg-gradient-trust' : i === 2 ? 'bg-gradient-warm' : 'bg-gradient-dark'} flex items-center justify-center shadow-card`}>
                        <Icon className="w-20 h-20 text-primary-foreground/30" />
                      </div>
                      {/* Floating badge */}
                      <div className="absolute -bottom-4 left-6 bg-card rounded-xl shadow-elevated px-4 py-3 border border-border">
                        <div className="flex items-center gap-2">
                          <div className="w-8 h-8 rounded-lg bg-success/10 flex items-center justify-center">
                            <CheckCircle2 className="w-4 h-4 text-success" />
                          </div>
                          <div>
                            <p className="text-xs text-muted-foreground">核心能力</p>
                            <p className="text-sm font-semibold text-foreground">{feat.items.length}项功能</p>
                          </div>
                        </div>
                      </div>
                    </div>
                  </div>

                  {/* Content */}
                  <div className="flex-1 w-full">
                    <div className="w-12 h-12 rounded-xl bg-primary/5 flex items-center justify-center mb-4">
                      <Icon className="w-6 h-6 text-primary" />
                    </div>
                    <h2 className="text-h2 text-foreground mb-2">{feat.title}</h2>
                    <p className="text-body-lg text-muted-foreground mb-6">{feat.subtitle}</p>
                    <ul className="space-y-3 mb-6">
                      {feat.items.map((item, j) => (
                        <li key={j} className="flex items-center gap-3">
                          <CheckCircle2 className="w-4.5 h-4.5 text-success shrink-0" />
                          <span className="text-body text-foreground">{item}</span>
                        </li>
                      ))}
                    </ul>
                  </div>
                </div>
              )
            })}
          </div>
        </div>
      </section>

      {/* CTA */}
      <section className="py-16 bg-gradient-subtle">
        <div className="container mx-auto px-4 md:px-8 text-center">
          <h2 className="text-h2 text-foreground mb-4">功能如此强大，不如亲自体验</h2>
          <Link to="/trial">
            <Button variant="gradient" size="xl" className="gap-2">
              立即免费试用 <ArrowRight className="w-4 h-4" />
            </Button>
          </Link>
        </div>
      </section>
    </div>
  )
}
