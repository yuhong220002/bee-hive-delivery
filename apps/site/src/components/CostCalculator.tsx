import { useState } from 'react'
import { Link } from 'react-router-dom'
import { ArrowRight, TrendingDown } from 'lucide-react'
import { Button } from '@/components/ui/button'
import { Card, CardContent } from '@/components/ui/card'

export default function CostCalculator() {
  const [staff, setStaff] = useState(3)
  const [salary, setSalary] = useState(5000)
  const ratio = 0.7

  const monthCost = staff * salary
  const monthlySaving = Math.round(monthCost * ratio)
  const yearlySaving = monthlySaving * 12

  return (
    <section className="py-20">
      <div className="container mx-auto px-4 md:px-8">
        <div className="text-center mb-12">
          <div className="w-12 h-12 rounded-xl bg-primary/5 flex items-center justify-center mx-auto mb-4">
            <TrendingDown className="w-6 h-6 text-primary" />
          </div>
          <h2 className="text-h1 text-foreground mb-3">算一算，您能省多少钱？</h2>
          <p className="text-body-lg text-muted-foreground">AI替代70%重复工作，为您省出真金白银</p>
        </div>

        <Card className="max-w-2xl mx-auto border-0 shadow-elevated overflow-hidden">
          <CardContent className="p-0">
            <div className="p-6 md:p-8 space-y-8">
              {/* Staff Slider */}
              <div>
                <div className="flex items-center justify-between mb-3">
                  <label className="text-sm font-medium text-foreground">客服人数</label>
                  <span className="text-lg font-bold text-primary">{staff} 人</span>
                </div>
                <input
                  type="range"
                  min={1}
                  max={10}
                  value={staff}
                  onChange={(e) => setStaff(Number(e.target.value))}
                  className="w-full h-2 rounded-full appearance-none cursor-pointer accent-primary"
                  style={{
                    background: `linear-gradient(to right, hsl(var(--primary)) 0%, hsl(var(--primary)) ${(staff / 10) * 100}%, hsl(var(--border)) ${(staff / 10) * 100}%, hsl(var(--border)) 100%)`
                  }}
                />
                <div className="flex justify-between text-xs text-muted-foreground mt-1">
                  <span>1人</span>
                  <span>10人</span>
                </div>
              </div>

              {/* Salary Input */}
              <div>
                <div className="flex items-center justify-between mb-3">
                  <label className="text-sm font-medium text-foreground">平均月薪</label>
                  <span className="text-lg font-bold text-primary">¥{salary.toLocaleString()}</span>
                </div>
                <input
                  type="range"
                  min={3000}
                  max={15000}
                  step={500}
                  value={salary}
                  onChange={(e) => setSalary(Number(e.target.value))}
                  className="w-full h-2 rounded-full appearance-none cursor-pointer accent-primary"
                  style={{
                    background: `linear-gradient(to right, hsl(var(--primary)) 0%, hsl(var(--primary)) ${((salary - 3000) / 12000) * 100}%, hsl(var(--border)) ${((salary - 3000) / 12000) * 100}%, hsl(var(--border)) 100%)`
                  }}
                />
                <div className="flex justify-between text-xs text-muted-foreground mt-1">
                  <span>¥3,000</span>
                  <span>¥15,000</span>
                </div>
              </div>
            </div>

            {/* Results */}
            <div className="border-t border-border bg-gradient-subtle p-6 md:p-8">
              <div className="grid grid-cols-3 gap-4 text-center">
                <div>
                  <p className="text-xs text-muted-foreground mb-1">月人力成本</p>
                  <p className="text-lg font-bold text-foreground">¥{monthCost.toLocaleString()}</p>
                </div>
                <div>
                  <p className="text-xs text-muted-foreground mb-1">月节省金额</p>
                  <p className="text-2xl font-bold text-primary">¥{monthlySaving.toLocaleString()}</p>
                  <div className="flex items-center justify-center gap-1 mt-0.5">
                    <TrendingDown className="w-3 h-3 text-success" />
                    <span className="text-xs text-success font-medium">节省70%</span>
                  </div>
                </div>
                <div>
                  <p className="text-xs text-muted-foreground mb-1">年节省金额</p>
                  <p className="text-lg font-bold text-foreground">¥{yearlySaving.toLocaleString()}</p>
                </div>
              </div>

              <div className="mt-6 text-center">
                <Link to="/trial">
                  <Button variant="gradient" size="lg" className="gap-2">
                    立即试用，开始省钱 <ArrowRight className="w-4 h-4" />
                  </Button>
                </Link>
              </div>
            </div>
          </CardContent>
        </Card>
      </div>
    </section>
  )
}
