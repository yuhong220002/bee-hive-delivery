import { useState } from 'react'
import { Link } from 'react-router-dom'
import { ArrowRight, CheckCircle2, AlertTriangle, Lightbulb, Package } from 'lucide-react'
import { Button } from '@/components/ui/button'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { SOLUTIONS_DATA } from '@/data/content'
import { cn } from '@/lib/utils'

const gradientMap = {
  primary: 'bg-gradient-primary',
  secondary: 'bg-gradient-trust',
  trust: 'bg-gradient-warm',
}

export default function Solutions() {
  const [active, setActive] = useState(0)
  const sol = SOLUTIONS_DATA[active]

  return (
    <div className="pt-24 pb-16">
      {/* Hero */}
      <section className="py-16 bg-gradient-subtle">
        <div className="container mx-auto px-4 md:px-8 text-center">
          <h1 className="text-h1 text-foreground mb-3">解决方案</h1>
          <p className="text-body-lg text-muted-foreground max-w-xl mx-auto">
            针对不同类型的美妆商家，提供定制化AI运营方案
          </p>
        </div>
      </section>

      {/* Solution Tabs */}
      <section className="py-20">
        <div className="container mx-auto px-4 md:px-8">
          {/* Tab Selector */}
          <div className="flex flex-wrap justify-center gap-3 mb-12">
            {SOLUTIONS_DATA.map((s, i) => (
              <button
                key={s.id}
                onClick={() => setActive(i)}
                className={cn(
                  'px-6 py-3 rounded-xl text-sm font-medium transition-all duration-200 border',
                  active === i
                    ? 'bg-primary text-primary-foreground border-primary shadow-sm'
                    : 'bg-card text-muted-foreground border-border hover:border-primary/30 hover:text-foreground'
                )}
              >
                {s.title.replace('解决方案', '')}
              </button>
            ))}
          </div>

          {/* Solution Detail */}
          <div className="max-w-4xl mx-auto animate-fade-in" key={active}>
            {/* Header Card */}
            <div className={cn('rounded-2xl p-8 md:p-10 mb-8 text-primary-foreground', gradientMap[sol.color])}>
              <h2 className="text-h2 text-primary-foreground mb-2">{sol.title}</h2>
              <p className="text-body-lg text-primary-foreground/70">适用对象：{sol.target}</p>
            </div>

            <div className="grid grid-cols-1 md:grid-cols-3 gap-6">
              {/* Pain Points */}
              <Card className="border-0 shadow-card">
                <CardHeader className="pb-3">
                  <div className="flex items-center gap-2 mb-1">
                    <AlertTriangle className="w-4 h-4 text-secondary" />
                    <CardTitle className="text-base">核心痛点</CardTitle>
                  </div>
                </CardHeader>
                <CardContent>
                  <ul className="space-y-3">
                    {sol.painPoints.map((p, i) => (
                      <li key={i} className="flex items-start gap-2.5">
                        <span className="w-1.5 h-1.5 rounded-full bg-secondary mt-2 shrink-0" />
                        <span className="text-sm text-foreground/78">{p}</span>
                      </li>
                    ))}
                  </ul>
                </CardContent>
              </Card>

              {/* Solutions */}
              <Card className="border-0 shadow-card">
                <CardHeader className="pb-3">
                  <div className="flex items-center gap-2 mb-1">
                    <Lightbulb className="w-4 h-4 text-primary" />
                    <CardTitle className="text-base">解决方案</CardTitle>
                  </div>
                </CardHeader>
                <CardContent>
                  <ul className="space-y-3">
                    {sol.solutions.map((s, i) => (
                      <li key={i} className="flex items-start gap-2.5">
                        <CheckCircle2 className="w-4 h-4 text-success mt-0.5 shrink-0" />
                        <span className="text-sm text-foreground">{s}</span>
                      </li>
                    ))}
                  </ul>
                </CardContent>
              </Card>

              {/* Deliverables */}
              <Card className="border-0 shadow-card">
                <CardHeader className="pb-3">
                  <div className="flex items-center gap-2 mb-1">
                    <Package className="w-4 h-4 text-secondary" />
                    <CardTitle className="text-base">交付内容</CardTitle>
                  </div>
                </CardHeader>
                <CardContent>
                  <ul className="space-y-3">
                    {sol.deliverables.map((d, i) => (
                      <li key={i} className="flex items-start gap-2.5">
                        <CheckCircle2 className="w-4 h-4 text-primary mt-0.5 shrink-0" />
                        <span className="text-sm text-foreground">{d}</span>
                      </li>
                    ))}
                  </ul>
                </CardContent>
              </Card>
            </div>

            <div className="text-center mt-10">
              <Link to="/trial">
                <Button variant="gradient" size="lg" className="gap-2">
                  获取此方案 <ArrowRight className="w-4 h-4" />
                </Button>
              </Link>
            </div>
          </div>
        </div>
      </section>
    </div>
  )
}
