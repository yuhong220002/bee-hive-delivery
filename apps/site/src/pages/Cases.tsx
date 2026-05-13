import { useState } from 'react'
import { Link } from 'react-router-dom'
import { ArrowRight, X, CheckCircle2, Quote } from 'lucide-react'
import { Button } from '@/components/ui/button'
import { Card, CardContent } from '@/components/ui/card'
import { CASE_PREVIEWS } from '@/data/content'
import { cn } from '@/lib/utils'

const FILTER_OPTIONS = ['全部', '美妆实体店', '私域团购', '品牌', 'KOL/KOC']

export default function Cases() {
  const [filter, setFilter] = useState('全部')
  const [detail, setDetail] = useState<number | null>(null)

  const filtered = filter === '全部'
    ? CASE_PREVIEWS
    : filter === 'KOL/KOC'
      ? CASE_PREVIEWS.filter((c) => c.tag === 'KOL/KOC')
      : CASE_PREVIEWS.filter((c) => c.tag.includes(filter.replace('美妆', '')))

  const openCase = detail !== null ? CASE_PREVIEWS.find((c) => c.id === detail) : null

  return (
    <div className="pt-24 pb-16">
      {/* Hero */}
      <section className="py-16 bg-gradient-subtle">
        <div className="container mx-auto px-4 md:px-8 text-center">
          <h1 className="text-h1 text-foreground mb-3">客户案例</h1>
          <p className="text-body-lg text-muted-foreground max-w-xl mx-auto">
            看看同行商家如何借助小翊AI实现降本增效
          </p>
        </div>
      </section>

      {/* Filter + Cases */}
      <section className="py-16">
        <div className="container mx-auto px-4 md:px-8">
          {/* Filter */}
          <div className="flex justify-center gap-2 mb-10">
            {FILTER_OPTIONS.map((f) => (
              <button
                key={f}
                onClick={() => setFilter(f)}
                className={cn(
                  'px-5 py-2 rounded-full text-sm font-medium transition-all border',
                  filter === f
                    ? 'bg-primary text-primary-foreground border-primary'
                    : 'bg-card text-muted-foreground border-border hover:border-primary/30'
                )}
              >
                {f}
              </button>
            ))}
          </div>

          {/* Cards */}
          <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-6 max-w-5xl mx-auto">
            {filtered.map((c) => (
              <Card key={c.id} className="border-0 shadow-card hover:shadow-elevated transition-all duration-300 hover:-translate-y-1 overflow-hidden">
                <CardContent className="p-0">
                  {/* Top color bar */}
                  <div className="h-1.5 bg-gradient-primary" />
                  <div className="p-6">
                    <span className="inline-block px-3 py-1 rounded-full text-xs font-medium bg-primary/5 text-primary mb-3">{c.tag}</span>
                    <h3 className="text-lg font-semibold text-foreground mb-3">{c.name}</h3>
                    <div className="space-y-2 mb-4">
                      <p className="text-sm text-secondary">
                        <span className="font-medium">痛点：</span>{c.painPoint}
                      </p>
                      <p className="text-sm text-success font-medium">{c.result}</p>
                    </div>

                    {/* Mini metrics */}
                    <div className="grid grid-cols-2 gap-2 mb-4">
                      {c.detail.metrics.slice(0, 2).map((m, i) => (
                        <div key={i} className="bg-muted/50 rounded-lg p-2.5">
                          <p className="text-[10px] text-muted-foreground">{m.label}</p>
                          <p className="text-sm font-bold text-foreground">{m.value}</p>
                        </div>
                      ))}
                    </div>

                    <Button variant="ghost" size="sm" className="gap-1 text-primary hover:text-primary w-full justify-center" onClick={() => setDetail(c.id)}>
                      查看完整案例 <ArrowRight className="w-3.5 h-3.5" />
                    </Button>
                  </div>
                </CardContent>
              </Card>
            ))}
          </div>

          <p className="text-center text-xs text-muted-foreground/50 mt-8">* 冷启动期，以上为内测数据仅供参考</p>
        </div>
      </section>

      {/* Detail Modal */}
      {openCase && (
        <div className="fixed inset-0 bg-foreground/50 backdrop-blur-sm z-50 flex items-center justify-center p-4 animate-fade-in" onClick={() => setDetail(null)}>
          <div className="bg-card rounded-2xl shadow-elevated max-w-lg w-full max-h-[85vh] overflow-y-auto" onClick={(e) => e.stopPropagation()}>
            <div className="flex items-center justify-between p-6 border-b border-border">
              <div>
                <span className="inline-block px-3 py-1 rounded-full text-xs font-medium bg-primary/5 text-primary mb-2">{openCase.tag}</span>
                <h3 className="text-lg font-semibold text-foreground">{openCase.name}</h3>
              </div>
              <button onClick={() => setDetail(null)} className="text-muted-foreground hover:text-foreground"><X className="w-5 h-5" /></button>
            </div>
            <div className="p-6 space-y-6">
              <div>
                <h4 className="text-sm font-semibold text-foreground mb-2">商家背景</h4>
                <p className="text-sm text-muted-foreground">{openCase.detail.background}</p>
              </div>
              <div>
                <h4 className="text-sm font-semibold text-foreground mb-3">使用过程</h4>
                <div className="space-y-2">
                  {openCase.detail.process.map((p, i) => (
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
                  {openCase.detail.metrics.map((m, i) => (
                    <div key={i} className="p-3 rounded-lg bg-success/5 border border-success/10">
                      <p className="text-xs text-muted-foreground mb-0.5">{m.label}</p>
                      <p className="text-sm font-bold text-success">{m.value}</p>
                    </div>
                  ))}
                </div>
              </div>
              <div className="bg-muted/50 rounded-xl p-4">
                <Quote className="w-5 h-5 text-primary/30 mb-2" />
                <p className="text-sm text-foreground italic mb-2">"{openCase.detail.quote}"</p>
                <p className="text-xs text-muted-foreground">—— {openCase.detail.author}</p>
              </div>
            </div>
            <div className="p-6 pt-0">
              <Link to="/trial" onClick={() => setDetail(null)}>
                <Button variant="gradient" className="w-full gap-2">我也要试用 <ArrowRight className="w-4 h-4" /></Button>
              </Link>
            </div>
          </div>
        </div>
      )}
    </div>
  )
}
