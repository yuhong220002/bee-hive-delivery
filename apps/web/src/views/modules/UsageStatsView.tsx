import { useState, useEffect } from 'react'
import { AlertTriangle, ChevronLeft, ChevronRight } from 'lucide-react'
import { fetchWithAuth } from '@/lib/api'

type DailyStat = {
  date: string
  users: number
  messages: number
}

type StatsSummary = {
  todayMessages: { used: number; limit: number }
  monthMessages: { used: number; limit: number }
  avgMessages: number
}

function formatDate(dateStr: string): string {
  const date = new Date(dateStr)
  return date.toLocaleDateString('zh-CN', { month: '2-digit', day: '2-digit' })
}

function UsageStatsView() {
  const [summary, setSummary] = useState<StatsSummary | null>(null)
  const [dailyStats, setDailyStats] = useState<DailyStat[]>([])
  const [loading, setLoading] = useState(true)
  const [page, setPage] = useState(1)
  const [totalPages, setTotalPages] = useState(1)
  const [total, setTotal] = useState(0)
  const pageSize = 7

  useEffect(() => {
    fetchSummary()
  }, [])

  useEffect(() => {
    fetchDailyStats(page)
  }, [page])

  const fetchSummary = async () => {
    try {
      const res = await fetchWithAuth('/api/admin/v1/usage/stats')
      const json = await res.json()
      if (json.code === 0) {
        setSummary(json.data)
      }
    } catch (err) {
      console.error('Failed to fetch summary:', err)
    }
  }

  const fetchDailyStats = async (pageNum: number) => {
    setLoading(true)
    try {
      const res = await fetchWithAuth(`/api/admin/v1/usage/daily?page=${pageNum}&pageSize=${pageSize}`)
      const json = await res.json()
      if (json.code === 0) {
        setDailyStats(json.data.list)
        setTotalPages(json.data.totalPages)
        setTotal(json.data.total)
      }
    } catch (err) {
      console.error('Failed to fetch daily stats:', err)
    } finally {
      setLoading(false)
    }
  }

  const todayOverage = summary && summary.todayMessages.used > summary.todayMessages.limit
  const monthOverage = summary && summary.monthMessages.used > summary.monthMessages.limit

  return (
    <div className="space-y-5">
      {/* 统计卡片区域 */}
      <div className="grid grid-cols-3 gap-4">
        {/* 今日消息 */}
        <div className={`rounded-xl border bg-white p-4 ${todayOverage ? 'border-destructive/50 bg-destructive/5' : 'border-border/80'}`}>
          <div className="flex items-start justify-between">
            <div>
              <p className="text-[10px] uppercase tracking-wide text-muted-foreground">今日消息</p>
              <p className="mt-1 text-xl font-semibold text-foreground">
                {summary ? summary.todayMessages.used.toLocaleString() : '-'}
                <span className="text-sm font-normal text-muted-foreground">
                  /{summary ? summary.todayMessages.limit.toLocaleString() : '-'}
                </span>
              </p>
            </div>
            {todayOverage && (
              <div className="flex items-center gap-1 rounded-full bg-destructive/10 px-2 py-1">
                <AlertTriangle className="h-3 w-3 text-destructive" />
                <span className="text-xs font-medium text-destructive">超限</span>
              </div>
            )}
          </div>
          {todayOverage && summary && (
            <p className="mt-2 text-xs text-destructive">
              已超出 {(summary.todayMessages.used - summary.todayMessages.limit).toLocaleString()} 条
            </p>
          )}
        </div>

        {/* 本月消息 */}
        <div className={`rounded-xl border bg-white p-4 ${monthOverage ? 'border-destructive/50 bg-destructive/5' : 'border-border/80'}`}>
          <div className="flex items-start justify-between">
            <div>
              <p className="text-[10px] uppercase tracking-wide text-muted-foreground">本月消息总量</p>
              <p className="mt-1 text-xl font-semibold text-foreground">
                {summary ? summary.monthMessages.used.toLocaleString() : '-'}
                <span className="text-sm font-normal text-muted-foreground">
                  /{summary ? summary.monthMessages.limit.toLocaleString() : '-'}
                </span>
              </p>
            </div>
            {monthOverage && (
              <div className="flex items-center gap-1 rounded-full bg-destructive/10 px-2 py-1">
                <AlertTriangle className="h-3 w-3 text-destructive" />
                <span className="text-xs font-medium text-destructive">超限</span>
              </div>
            )}
          </div>
          {monthOverage && summary && (
            <p className="mt-2 text-xs text-destructive">
              已超出 {(summary.monthMessages.used - summary.monthMessages.limit).toLocaleString()} 条
            </p>
          )}
        </div>

        {/* 人均消息数 */}
        <div className="rounded-xl border border-border/80 bg-white p-4">
          <p className="text-[10px] uppercase tracking-wide text-muted-foreground">人均消息数</p>
          <p className="mt-1 text-xl font-semibold text-foreground">
            {summary ? summary.avgMessages : '-'}
          </p>
          <p className="mt-1 text-xs text-muted-foreground">条/用户</p>
        </div>
      </div>

      {/* 表格区域 */}
      <div className="rounded-xl border border-border/80 bg-white">
        <div className="flex items-center justify-between border-b border-border/70 px-4 py-3">
          <p className="text-sm font-semibold text-foreground">每日明细</p>
          <p className="text-xs text-muted-foreground">
            共 {total} 条，第 {page} / {totalPages} 页
          </p>
        </div>
        <table className="w-full text-left text-sm">
          <thead className="bg-muted/70 text-xs uppercase tracking-[0.12em] text-muted-foreground">
            <tr>
              <th className="px-4 py-3 font-medium">日期</th>
              <th className="px-4 py-3 font-medium">人次</th>
              <th className="px-4 py-3 font-medium">消息数</th>
            </tr>
          </thead>
          <tbody>
            {loading ? (
              <tr>
                <td colSpan={3} className="px-4 py-8 text-center text-muted-foreground">
                  加载中...
                </td>
              </tr>
            ) : dailyStats.length === 0 ? (
              <tr>
                <td colSpan={3} className="px-4 py-8 text-center text-muted-foreground">
                  暂无数据
                </td>
              </tr>
            ) : (
              dailyStats.map((stat, index) => (
                <tr
                  key={stat.date}
                  className={`border-t border-border/70 ${index % 2 === 0 ? 'bg-white' : 'bg-muted/20'}`}
                >
                  <td className="px-4 py-3 text-foreground">{formatDate(stat.date)}</td>
                  <td className="px-4 py-3 text-foreground">{stat.users}</td>
                  <td className="px-4 py-3 text-foreground">{stat.messages.toLocaleString()}</td>
                </tr>
              ))
            )}
          </tbody>
        </table>

        {/* 分页 */}
        <div className="flex items-center justify-end gap-2 border-t border-border/70 px-4 py-3">
          <button
            type="button"
            onClick={() => setPage(p => Math.max(1, p - 1))}
            disabled={page <= 1}
            className="flex items-center gap-1 rounded-md px-3 py-1.5 text-xs text-muted-foreground hover:bg-muted disabled:cursor-not-allowed disabled:opacity-50"
          >
            <ChevronLeft className="h-4 w-4" />
            上一页
          </button>
          <span className="text-xs text-muted-foreground">
            {page} / {totalPages}
          </span>
          <button
            type="button"
            onClick={() => setPage(p => Math.min(totalPages, p + 1))}
            disabled={page >= totalPages}
            className="flex items-center gap-1 rounded-md px-3 py-1.5 text-xs text-muted-foreground hover:bg-muted disabled:cursor-not-allowed disabled:opacity-50"
          >
            下一页
            <ChevronRight className="h-4 w-4" />
          </button>
        </div>
      </div>
    </div>
  )
}

export default UsageStatsView
