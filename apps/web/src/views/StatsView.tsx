import { useState, useEffect } from 'react'
import {
  MessageSquareText,
  Bot,
  Clock,
  TrendingUp,
  TrendingDown,
  BarChart3,
} from 'lucide-react'
import { fetchWithAuth } from '@/lib/api'

type StatItem = {
  value: number
  unit: string
  trend: number
}

type OverviewStats = {
  todayConversations: StatItem
  aiAutoReplyRate: StatItem
  avgResponseTime: StatItem
  transferRate: StatItem
}

type DailyStat = {
  date: string
  conversations: number
  aiReplies: number
  transferCount: number
}

const STAT_CARDS: { key: keyof OverviewStats; label: string; icon: typeof MessageSquareText; desc: string; invertTrend?: boolean }[] = [
  { key: 'todayConversations', label: '今日会话', icon: MessageSquareText, desc: '当日产生的会话总数' },
  { key: 'aiAutoReplyRate', label: 'AI自动回复率', icon: Bot, desc: 'AI独立完成回复的比例' },
  { key: 'avgResponseTime', label: '平均响应时间', icon: Clock, desc: 'AI首次回复的平均耗时', invertTrend: true },
  { key: 'transferRate', label: '转人工率', icon: BarChart3, desc: '会话转人工处理占比', invertTrend: true },
]

function StatsView() {
  const [stats, setStats] = useState<OverviewStats | null>(null)
  const [dailyStats] = useState<DailyStat[]>([
    { date: '04-26', conversations: 245, aiReplies: 210, transferCount: 31 },
    { date: '04-27', conversations: 268, aiReplies: 232, transferCount: 35 },
    { date: '04-28', conversations: 302, aiReplies: 264, transferCount: 38 },
    { date: '04-29', conversations: 275, aiReplies: 238, transferCount: 34 },
    { date: '04-30', conversations: 318, aiReplies: 278, transferCount: 40 },
    { date: '05-01', conversations: 256, aiReplies: 220, transferCount: 32 },
    { date: '05-02', conversations: 243, aiReplies: 208, transferCount: 30 },
    { date: '05-03', conversations: 271, aiReplies: 235, transferCount: 34 },
    { date: '05-04', conversations: 286, aiReplies: 245, transferCount: 36 },
    { date: '05-05', conversations: 312, aiReplies: 271, transferCount: 41 },
    { date: '05-06', conversations: 298, aiReplies: 260, transferCount: 38 },
    { date: '05-07', conversations: 345, aiReplies: 302, transferCount: 43 },
    { date: '05-08', conversations: 330, aiReplies: 289, transferCount: 41 },
    { date: '05-09', conversations: 328, aiReplies: 286, transferCount: 42 },
  ])

  useEffect(() => {
    fetchWithAuth('/api/admin/v1/overview/stats')
      .then((res) => res.json())
      .then((json) => {
        if (json.code === 0 && json.data) setStats(json.data)
      })
      .catch(() => {})
  }, [])

  const maxConversations = Math.max(...dailyStats.map((d) => d.conversations))

  return (
    <div className="h-full overflow-y-auto">
      <div className="mx-auto max-w-6xl px-6 py-6">
        {/* Stats — 4 cards in one row */}
        <div className="mt-6 grid grid-cols-4 gap-4">
          {STAT_CARDS.map(({ key, label, icon: Icon, desc, invertTrend }) => {
            const stat = stats?.[key]
            const trendUp = (stat?.trend ?? 0) > 0
            const trendGood = invertTrend ? !trendUp : trendUp

            return (
              <div
                key={key}
                className="rounded-lg border border-border/50 bg-white px-5 py-4 transition-shadow hover:shadow-sm"
              >
                <div className="flex items-center justify-between">
                  <div className="flex items-center gap-2 text-muted-foreground">
                    <Icon className="h-4 w-4" />
                    <span className="text-xs font-medium">{label}</span>
                  </div>
                  {stat && (
                    <div className={`flex items-center gap-1 text-xs font-medium ${trendGood ? 'text-emerald-600' : 'text-red-500'}`}>
                      {trendUp ? <TrendingUp className="h-3 w-3" /> : <TrendingDown className="h-3 w-3" />}
                      {trendUp ? '+' : ''}{stat.trend}%
                    </div>
                  )}
                </div>
                <div className="mt-3 flex items-end gap-1">
                  <span className="text-3xl font-bold tracking-tight text-foreground">
                    {stat?.value ?? '—'}
                  </span>
                  <span className="mb-1 text-sm text-muted-foreground">{stat?.unit ?? ''}</span>
                </div>
                <p className="mt-2 text-xs text-muted-foreground/70">{desc}</p>
              </div>
            )
          })}
        </div>

        {/* Trend chart — simple bar chart */}
        <div className="mt-5 rounded-lg border border-border/40 bg-white px-5 py-4">
          <h2 className="text-sm font-semibold text-foreground">近14日会话趋势</h2>
          <div className="mt-4 flex items-end gap-3" style={{ height: 180 }}>
            {dailyStats.map((d) => {
              const barHeight = Math.round((d.conversations / maxConversations) * 160)
              return (
                <div key={d.date} className="flex flex-1 flex-col items-center gap-1">
                  <span className="text-xs font-medium text-foreground">{d.conversations}</span>
                  <div className="w-full rounded-t bg-primary" style={{ height: barHeight }} />
                  <span className="text-xs text-muted-foreground">{d.date}</span>
                </div>
              )
            })}
          </div>
        </div>

        {/* Daily detail table */}
        <div className="mt-5 rounded-lg border border-border/40 bg-white px-5 py-4">
          <h2 className="text-sm font-semibold text-foreground">每日明细</h2>
          <table className="mt-3 w-full text-sm">
            <thead>
              <tr className="border-b border-border/40 text-left text-xs text-muted-foreground">
                <th className="pb-2 font-medium">日期</th>
                <th className="pb-2 font-medium">会话数</th>
                <th className="pb-2 font-medium">AI回复数</th>
                <th className="pb-2 font-medium">AI回复率</th>
                <th className="pb-2 font-medium">转人工数</th>
              </tr>
            </thead>
            <tbody>
              {dailyStats.map((d) => (
                <tr key={d.date} className="border-b border-border/20 last:border-0">
                  <td className="py-2.5 text-foreground">{d.date}</td>
                  <td className="py-2.5 text-foreground">{d.conversations}</td>
                  <td className="py-2.5 text-foreground">{d.aiReplies}</td>
                  <td className="py-2.5 text-foreground">{Math.round((d.aiReplies / d.conversations) * 100)}%</td>
                  <td className="py-2.5 text-foreground">{d.transferCount}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>
    </div>
  )
}

export default StatsView
