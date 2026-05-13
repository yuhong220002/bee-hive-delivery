import { useNavigate, useLocation } from 'react-router-dom'
import { TrendingUp, TrendingDown, Users, MessageSquare, ShoppingCart, Repeat, UserPlus, UserMinus } from 'lucide-react'

const CARDS = [
  { key: 'total', label: '私域用户总数', value: '24,473', change: '+12%', up: true, icon: Users, color: '#6366f1', path: '/analytics/total' },
  { key: 'active', label: '开口用户数', value: '8,642', change: '+8.3%', up: true, icon: MessageSquare, color: '#3b82f6', path: '/analytics/active' },
  { key: 'purchase', label: '购买用户数', value: '3,842', change: '+15.2%', up: true, icon: ShoppingCart, color: '#22c55e', path: '/analytics/purchase' },
  { key: 'repurchase', label: '复购用户数', value: '1,286', change: '+6.8%', up: true, icon: Repeat, color: '#f59e0b', path: '/analytics/repurchase' },
  { key: 'referral', label: '裂变用户数', value: '526', change: '+23.1%', up: true, icon: UserPlus, color: '#ec4899', path: '/analytics/referral' },
  { key: 'churn', label: '流失用户数', value: '1,208', change: '-5.3%', up: false, icon: UserMinus, color: '#ef4444', path: '/analytics/churn' },
]

export function AnalyticsKPICards({ highlight }: { highlight?: string }) {
  const navigate = useNavigate()
  const location = useLocation()

  return (
    <div className="grid grid-cols-2 gap-3 md:grid-cols-3 lg:grid-cols-6">
      {CARDS.map((card) => {
        const isActive = highlight ? card.key === highlight : location.pathname === card.path
        const isClickable = !!card.path

        return (
          <div
            key={card.key}
            onClick={() => card.path ? navigate(card.path) : undefined}
            className={`rounded-xl border bg-white p-3 transition ${isClickable ? 'cursor-pointer hover:border-primary/40' : ''} ${isActive ? 'border-primary/30 bg-primary/3' : 'border-border/80'}`}
          >
            <div className="mb-2 flex items-center justify-between">
              <div
                className="flex h-7 w-7 items-center justify-center rounded-lg"
                style={{ backgroundColor: card.color + '18' }}
              >
                <div style={{ color: card.color }}><card.icon className="h-4 w-4" /></div>
              </div>
              <div className={`flex items-center gap-0.5 text-[10px] font-medium ${card.up ? 'text-success' : 'text-destructive'}`}>
                {card.up ? <TrendingUp className="h-3 w-3" /> : <TrendingDown className="h-3 w-3" />}
                {card.change}
              </div>
            </div>
            <p className="text-[10px] text-muted-foreground">{card.label}</p>
            <p className="mt-0.5 text-lg font-semibold text-foreground">{card.value}</p>
          </div>
        )
      })}
    </div>
  )
}
