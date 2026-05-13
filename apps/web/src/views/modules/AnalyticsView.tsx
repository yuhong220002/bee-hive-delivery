import { useEffect, useRef, useState } from 'react'
import Tabs, { type TabItem } from '@/components/widgets/Tabs'
import * as echarts from 'echarts/core'
import { BarChart, LineChart, PieChart, FunnelChart } from 'echarts/charts'
import { GridComponent, TooltipComponent, LegendComponent } from 'echarts/components'
import { CanvasRenderer } from 'echarts/renderers'
import type { EChartsCoreOption, ECharts } from 'echarts/core'

echarts.use([
  BarChart, LineChart, PieChart, FunnelChart,
  GridComponent, TooltipComponent, LegendComponent,
  CanvasRenderer,
])

const TABS: TabItem[] = [
  { key: 'overview', label: '概览' },
  { key: 'active', label: '开口用户' },
  { key: 'purchase', label: '购买用户' },
  { key: 'repurchase', label: '复购用户' },
  { key: 'churn', label: '流失用户' },
]

// ─── Mock Data ───────────────────────────────────────────────────────────────

const LIFE_CYCLE_TREND = [
  { date: '03/09', 入域: 186, 激活: 142, 开口: 86, 首购: 38, 复购: 12, 裂变: 5 },
  { date: '03/10', 入域: 203, 激活: 158, 开口: 95, 首购: 42, 复购: 15, 裂变: 8 },
  { date: '03/11', 入域: 178, 激活: 136, 开口: 82, 首购: 36, 复购: 13, 裂变: 6 },
  { date: '03/12', 入域: 245, 激活: 192, 开口: 108, 首购: 52, 复购: 18, 裂变: 12 },
  { date: '03/13', 入域: 198, 激活: 155, 开口: 96, 首购: 45, 复购: 16, 裂变: 9 },
  { date: '03/14', 入域: 156, 激活: 120, 开口: 72, 首购: 32, 复购: 11, 裂变: 6 },
  { date: '03/15', 入域: 212, 激活: 165, 开口: 98, 首购: 48, 复购: 17, 裂变: 10 },
]

const CONVERSION_TREND = [
  { date: '03/09', 开口率: 46.2, 首购率: 21.8, 复购率: 8.2 },
  { date: '03/10', 开口率: 48.3, 首购率: 22.6, 复购率: 9.1 },
  { date: '03/11', 开口率: 45.8, 首购率: 21.5, 复购率: 8.6 },
  { date: '03/12', 开口率: 51.2, 首购率: 24.8, 复购率: 10.2 },
  { date: '03/13', 开口率: 49.1, 首购率: 23.5, 复购率: 9.4 },
  { date: '03/14', 开口率: 46.5, 首购率: 21.2, 复购率: 8.3 },
  { date: '03/15', 开口率: 50.3, 首购率: 23.8, 复购率: 9.6 },
]

const PURCHASE_DISTRIBUTION = [
  { name: '玻尿酸精华液', value: 42 },
  { name: 'VC美白套装', value: 28 },
  { name: '氨基酸洁面', value: 18 },
  { name: '抗皱眼霜', value: 8 },
  { name: '补水面膜', value: 4 },
]

const SOURCE_DATA = [
  { name: '公众号', value: 35 },
  { name: '小程序', value: 28 },
  { name: '视频号', value: 18 },
  { name: '线下门店', value: 12 },
  { name: '其他', value: 7 },
]

const ACTIVE_TREND = [
  { date: '03/09', 开口人数: 86, 日均对话轮次: 3.2, 开口率: 46.2 },
  { date: '03/10', 开口人数: 95, 日均对话轮次: 4.1, 开口率: 48.3 },
  { date: '03/11', 开口人数: 82, 日均对话轮次: 3.8, 开口率: 45.8 },
  { date: '03/12', 开口人数: 108, 日均对话轮次: 5.2, 开口率: 51.2 },
  { date: '03/13', 开口人数: 96, 日均对话轮次: 4.5, 开口率: 49.1 },
  { date: '03/14', 开口人数: 72, 日均对话轮次: 3.9, 开口率: 46.5 },
  { date: '03/15', 开口人数: 98, 日均对话轮次: 4.8, 开口率: 50.3 },
]

const DIALOGUE_ROUNDS = [
  { label: '1-2轮', value: 32 },
  { label: '3-5轮', value: 41 },
  { label: '6-10轮', value: 18 },
  { label: '10轮以上', value: 9 },
]

const AVG_PRICE_TREND = [
  { date: '03/09', 均价: 285 },
  { date: '03/10', 均价: 312 },
  { date: '03/11', 均价: 298 },
  { date: '03/12', 均价: 356 },
  { date: '03/13', 均价: 328 },
  { date: '03/14', 均价: 305 },
  { date: '03/15', 均价: 328 },
]

const FIRST_PURCHASE_TIME = [
  { label: '7天内', value: 32 },
  { label: '8-14天', value: 25 },
  { label: '15-30天', value: 20 },
  { label: '31-60天', value: 12 },
  { label: '60天以上', value: 11 },
]

const REPURCHASE_INTERVAL = [
  { label: '7天内', value: 35 },
  { label: '8-14天', value: 28 },
  { label: '15-30天', value: 22 },
  { label: '31-60天', value: 10 },
  { label: '60天以上', value: 5 },
]

const REPURCHASE_TREND = [
  { date: '03/09', 复购人数: 12, 复购率: 8.2, 客单价: 298 },
  { date: '03/10', 复购人数: 15, 复购率: 9.1, 客单价: 326 },
  { date: '03/11', 复购人数: 13, 复购率: 8.6, 客单价: 315 },
  { date: '03/12', 复购人数: 18, 复购率: 10.2, 客单价: 348 },
  { date: '03/13', 复购人数: 16, 复购率: 9.4, 客单价: 332 },
  { date: '03/14', 复购人数: 11, 复购率: 8.3, 客单价: 318 },
  { date: '03/15', 复购人数: 17, 复购率: 9.6, 客单价: 341 },
]

const CHURN_TREND = [
  { date: '03/09', 流失人数: 18, 流失率: 4.2, 挽回率: 11.2 },
  { date: '03/10', 流失人数: 22, 流失率: 4.5, 挽回率: 12.1 },
  { date: '03/11', 流失人数: 16, 流失率: 4.3, 挽回率: 11.8 },
  { date: '03/12', 流失人数: 28, 流失率: 5.1, 挽回率: 13.2 },
  { date: '03/13', 流失人数: 21, 流失率: 4.6, 挽回率: 12.0 },
  { date: '03/14', 流失人数: 24, 流失率: 4.8, 挽回率: 12.5 },
  { date: '03/15', 流失人数: 26, 流失率: 4.9, 挽回率: 12.3 },
]

const CHURN_CITY = [
  { name: '上海', value: 22 },
  { name: '北京', value: 18 },
  { name: '广州', value: 15 },
  { name: '深圳', value: 12 },
  { name: '杭州', value: 10 },
  { name: '成都', value: 8 },
  { name: '其他', value: 15 },
]

const CHURN_LEVEL = [
  { name: '钻石会员', value: 18 },
  { name: '金卡会员', value: 25 },
  { name: '银卡会员', value: 32 },
  { name: '普通会员', value: 25 },
]

// ─── Types & Constants ──────────────────────────────────────────────────────

type TabKey = 'overview' | 'active' | 'purchase' | 'repurchase' | 'churn'

const STAGES = ['入域', '激活', '开口', '首购', '复购', '裂变']

const STAGE_COLORS: Record<string, string> = {
  入域: '#6366f1', 激活: '#8b5cf6', 开口: '#3b82f6',
  首购: '#22c55e', 复购: '#f59e0b', 裂变: '#ec4899',
}

const RATE_COLORS: Record<string, string> = {
  开口率: '#3b82f6', 首购率: '#22c55e', 复购率: '#f59e0b',
  流失率: '#ef4444', 挽回率: '#22c55e', 裂变率: '#ec4899', 裂变系数: '#8b5cf6',
}

// ─── Helpers ─────────────────────────────────────────────────────────────────

function initChart(el: HTMLDivElement, option: EChartsCoreOption, height = 240): ECharts | null {
  if (!el || el.clientWidth === 0 || el.clientHeight === 0) return null
  const existing = echarts.getInstanceByDom(el)
  if (existing) existing.dispose()
  const chart = echarts.init(el)
  chart.setOption({ ...option, backgroundColor: 'transparent' })
  chart.resize({ height })
  return chart
}

const dispose = (c: ECharts | null) => { c?.dispose() }

// ─── Shared Components ──────────────────────────────────────────────────────

function ChartGrid({ children }: { children: React.ReactNode }) {
  return <div className="grid gap-4 lg:grid-cols-2">{children}</div>
}

function ChartCard({ title, subtitle, children }: { title: string; subtitle: string; children: React.ReactNode }) {
  return (
    <div className="rounded-xl border border-border/80 bg-white p-4">
      <p className="mb-1 text-xs font-semibold text-foreground">{title}</p>
      <p className="mb-3 text-[10px] text-muted-foreground">{subtitle}</p>
      {children}
    </div>
  )
}

function MetricGrid({ children }: { children: React.ReactNode }) {
  return <div className="grid grid-cols-2 gap-3 lg:grid-cols-4">{children}</div>
}

function MetricCard({ label, value, sub, up, change }: { label: string; value: string; sub: string; up?: boolean; change?: string }) {
  return (
    <div className="rounded-xl border border-border/80 bg-white p-3">
      <p className="text-[10px] text-muted-foreground">{label}</p>
      <div className="mt-1 flex items-baseline gap-1.5">
        <p className="text-lg font-semibold text-foreground">{value}</p>
        {change && (
          <span className={`flex items-center gap-0.5 text-[10px] font-medium ${up ? 'text-success' : 'text-destructive'}`}>
            {up ? '↑' : '↓'}
            {change}
          </span>
        )}
      </div>
      <p className="mt-0.5 text-[10px] text-muted-foreground">{sub}</p>
    </div>
  )
}

// ─── Main Component ──────────────────────────────────────────────────────────

// ─── Time Range Helpers ───────────────────────────────────────────────────────

type QuickRange = '7d' | '1m' | '3m'

function formatDate(d: Date) {
  return d.toISOString().split('T')[0]
}

function getDateRange(quick: QuickRange): { start: string; end: string } {
  const end = new Date()
  const start = new Date()
  if (quick === '7d') start.setDate(end.getDate() - 7)
  else if (quick === '1m') start.setMonth(end.getMonth() - 1)
  else start.setMonth(end.getMonth() - 3)
  return { start: formatDate(start), end: formatDate(end) }
}

const QUICK_LABELS: Record<QuickRange, string> = {
  '7d': '7天内',
  '1m': '近一个月',
  '3m': '近3个月',
}

// ─── Component ───────────────────────────────────────────────────────────────

function AnalyticsView() {
  const [activeTab, setActiveTab] = useState<TabKey>('overview')

  const [quickRange, setQuickRange] = useState<QuickRange | null>('7d')
  const [startDate, setStartDate] = useState(() => getDateRange('7d').start)
  const [endDate, setEndDate] = useState(() => getDateRange('7d').end)

  // TODO: 替换为真实 API 调用
  const onTimeFilterChange = async (params: { start: string; end: string; quick: QuickRange | null }) => {
    console.log('[时间筛选]', params)
    // 示例请求结构:
    // const res = await fetch(resolveUrl('/api/admin/v1/analytics/summary?' + new URLSearchParams({
    //   start_date: params.start,
    //   end_date: params.end,
    // }))
    // const data = await res.json()
    // setAnalyticsData(data)
  }

  const handleQuickChange = (range: QuickRange) => {
    setQuickRange(range)
    const { start, end } = getDateRange(range)
    setStartDate(start)
    setEndDate(end)
    onTimeFilterChange({ start, end, quick: range })
  }

  const handleStartChange = (val: string) => {
    setStartDate(val)
    setQuickRange(null)
    onTimeFilterChange({ start: val, end: endDate, quick: null })
  }

  const handleEndChange = (val: string) => {
    setEndDate(val)
    setQuickRange(null)
    onTimeFilterChange({ start: startDate, end: val, quick: null })
  }

  // Overview
  const overviewStackRef = useRef<HTMLDivElement>(null)
  const overviewLineRef = useRef<HTMLDivElement>(null)
  const overviewRateLineRef = useRef<HTMLDivElement>(null)
  const overviewFunnelRef = useRef<HTMLDivElement>(null)

  // Active
  const activeTrendRef = useRef<HTMLDivElement>(null)
  const activeRoundsRef = useRef<HTMLDivElement>(null)
  const activeSourceRef = useRef<HTMLDivElement>(null)

  // Purchase
  const purchaseTrendRef = useRef<HTMLDivElement>(null)
  const purchasePriceRef = useRef<HTMLDivElement>(null)
  const purchaseFirstTimeRef = useRef<HTMLDivElement>(null)
  const purchaseDonutRef = useRef<HTMLDivElement>(null)
  const purchaseSourceRef = useRef<HTMLDivElement>(null)

  // Repurchase
  const repurchaseTrendRef = useRef<HTMLDivElement>(null)
  const repurchaseIntervalRef = useRef<HTMLDivElement>(null)
  const repurchaseSourceRef = useRef<HTMLDivElement>(null)

  // Churn
  const churnTrendRef = useRef<HTMLDivElement>(null)
  const churnCityRef = useRef<HTMLDivElement>(null)
  const churnLevelRef = useRef<HTMLDivElement>(null)

  // ── Overview ──
  useEffect(() => {
    if (activeTab !== 'overview') return
    const c1 = initChart(overviewStackRef.current!, {
      tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' } },
      legend: { top: 0, right: 0, textStyle: { fontSize: 10, color: '#6b7280' }, itemWidth: 12, itemHeight: 8 },
      grid: { top: 28, left: 0, right: 16, bottom: 0, containLabel: true },
      xAxis: { type: 'category', data: LIFE_CYCLE_TREND.map(d => d.date), axisTick: { show: false }, axisLine: { show: false }, axisLabel: { fontSize: 10, color: '#9ca3af' } },
      yAxis: { type: 'value', splitLine: { lineStyle: { color: '#f3f4f6' } }, axisLabel: { fontSize: 10, color: '#9ca3af' } },
      series: STAGES.map(s => ({
        name: s, type: 'bar' as const, stack: 'total',
        data: LIFE_CYCLE_TREND.map(d => (d as any)[s]),
        itemStyle: { color: STAGE_COLORS[s], borderRadius: [0, 0, 0, 0] },
        barMaxWidth: 18,
      })),
    })
    const c2 = initChart(overviewLineRef.current!, {
      tooltip: { trigger: 'axis' },
      legend: { top: 0, right: 0, textStyle: { fontSize: 10, color: '#6b7280' }, itemWidth: 12, itemHeight: 8 },
      grid: { top: 28, left: 0, right: 16, bottom: 24, containLabel: true },
      xAxis: { type: 'category', data: LIFE_CYCLE_TREND.map(d => d.date), axisTick: { show: false }, axisLine: { show: false }, axisLabel: { fontSize: 10, color: '#9ca3af' } },
      yAxis: { type: 'value', splitLine: { lineStyle: { color: '#f3f4f6' } }, axisLabel: { fontSize: 10, color: '#9ca3af' } },
      series: ['入域', '开口', '首购'].map(s => ({
        name: s, type: 'line' as const,
        data: LIFE_CYCLE_TREND.map(d => (d as any)[s]),
        itemStyle: { color: STAGE_COLORS[s] },
        lineStyle: { width: 2 }, symbol: 'circle', symbolSize: 4, smooth: true,
      })),
    })
    const c3 = initChart(overviewRateLineRef.current!, {
      tooltip: { trigger: 'axis' },
      legend: { top: 0, right: 0, textStyle: { fontSize: 10, color: '#6b7280' }, itemWidth: 12, itemHeight: 8 },
      grid: { top: 28, left: 0, right: 16, bottom: 24, containLabel: true },
      xAxis: { type: 'category', data: CONVERSION_TREND.map(d => d.date), axisTick: { show: false }, axisLine: { show: false }, axisLabel: { fontSize: 10, color: '#9ca3af' } },
      yAxis: { type: 'value', splitLine: { lineStyle: { color: '#f3f4f6' } }, axisLabel: { fontSize: 10, color: '#9ca3af', formatter: '{value}%' } },
      series: (['开口率', '首购率', '复购率'] as string[]).map(s => ({
        name: s, type: 'line' as const,
        data: CONVERSION_TREND.map(d => (d as any)[s]),
        itemStyle: { color: RATE_COLORS[s] },
        lineStyle: { width: 2 }, symbol: 'circle', symbolSize: 4, smooth: true,
      })),
    })
    const c4 = initChart(overviewFunnelRef.current!, {
      tooltip: { trigger: 'item' },
      legend: { show: false },
      grid: { top: 0, left: 0, right: 0, bottom: 0, containLabel: true },
      series: [{
        type: 'funnel',
        left: '10%', top: 20, bottom: 20, width: '80%',
        minSize: '12%', maxSize: '100%',
        sort: 'descending',
        gap: 2,
        label: { show: true, position: 'inside', formatter: '{b}', fontSize: 11, color: '#fff' },
        data: [
          { value: 1200, name: '入域', itemStyle: { color: '#6366f1' } },
          { value: 920, name: '激活', itemStyle: { color: '#8b5cf6' } },
          { value: 635, name: '开口', itemStyle: { color: '#3b82f6' } },
          { value: 293, name: '首购', itemStyle: { color: '#22c55e' } },
          { value: 102, name: '复购', itemStyle: { color: '#f59e0b' } },
          { value: 56, name: '裂变', itemStyle: { color: '#ec4899' } },
        ],
      }],
    }, 260)
    return () => { dispose(c1); dispose(c2); dispose(c3); dispose(c4) }
  }, [activeTab])

  // ── Active ──
  useEffect(() => {
    if (activeTab !== 'active') return
    const c1 = initChart(activeTrendRef.current!, {
      tooltip: { trigger: 'axis' },
      legend: { top: 0, right: 0, textStyle: { fontSize: 10, color: '#6b7280' }, itemWidth: 12, itemHeight: 8 },
      grid: { top: 28, left: 0, right: 16, bottom: 24, containLabel: true },
      xAxis: { type: 'category', data: ACTIVE_TREND.map(d => d.date), axisTick: { show: false }, axisLine: { show: false }, axisLabel: { fontSize: 10, color: '#9ca3af' } },
      yAxis: { type: 'value', splitLine: { lineStyle: { color: '#f3f4f6' } }, axisLabel: { fontSize: 10, color: '#9ca3af' } },
      series: [
        { name: '开口人数', type: 'bar' as const, data: ACTIVE_TREND.map(d => d.开口人数), itemStyle: { color: '#3b82f6', borderRadius: [4, 4, 0, 0] }, barMaxWidth: 22 },
        { name: '开口率', type: 'line' as const, yAxisIndex: 0, data: ACTIVE_TREND.map(d => d.开口率), itemStyle: { color: '#f59e0b' }, lineStyle: { width: 2 }, symbol: 'circle', symbolSize: 4, smooth: true },
      ],
    })
    const c2 = initChart(activeRoundsRef.current!, {
      tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' } },
      legend: { show: false },
      grid: { top: 8, left: 0, right: 16, bottom: 24, containLabel: true },
      xAxis: { type: 'category', data: DIALOGUE_ROUNDS.map(d => d.label), axisTick: { show: false }, axisLine: { show: false }, axisLabel: { fontSize: 10, color: '#9ca3af' } },
      yAxis: { type: 'value', splitLine: { lineStyle: { color: '#f3f4f6' } }, axisLabel: { fontSize: 10, color: '#9ca3af', formatter: '{value}%' } },
      series: [{ type: 'bar', barMaxWidth: 36, data: DIALOGUE_ROUNDS.map(d => ({ value: d.value, itemStyle: { color: '#3b82f6', borderRadius: [4, 4, 0, 0] } })) }],
    })
    const c3 = initChart(activeSourceRef.current!, {
      tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' } },
      legend: { show: false },
      grid: { top: 8, left: 0, right: 16, bottom: 24, containLabel: true },
      xAxis: { type: 'value', splitLine: { lineStyle: { color: '#f3f4f6' } }, axisLabel: { fontSize: 10, color: '#9ca3af', formatter: '{value}%' } },
      yAxis: { type: 'category', data: SOURCE_DATA.map(d => d.name).reverse(), axisTick: { show: false }, axisLine: { show: false }, axisLabel: { fontSize: 10, color: '#6b7280' } },
      series: [{ type: 'bar', barMaxWidth: 14, data: SOURCE_DATA.map((d, i) => ({ value: d.value, itemStyle: { color: ['#3b82f6', '#6366f1', '#22c55e', '#f59e0b', '#94a3b8'][i], borderRadius: [0, 4, 4, 0] } })) }],
    }, 160)
    return () => { dispose(c1); dispose(c2); dispose(c3) }
  }, [activeTab])

  // ── Purchase ──
  useEffect(() => {
    if (activeTab !== 'purchase') return
    const c1 = initChart(purchaseTrendRef.current!, {
      tooltip: { trigger: 'axis' },
      legend: { top: 0, right: 0, textStyle: { fontSize: 10, color: '#6b7280' }, itemWidth: 12, itemHeight: 8 },
      grid: { top: 28, left: 0, right: 16, bottom: 24, containLabel: true },
      xAxis: { type: 'category', data: CONVERSION_TREND.map(d => d.date), axisTick: { show: false }, axisLine: { show: false }, axisLabel: { fontSize: 10, color: '#9ca3af' } },
      yAxis: { type: 'value', splitLine: { lineStyle: { color: '#f3f4f6' } }, axisLabel: { fontSize: 10, color: '#9ca3af', formatter: '{value}%' } },
      series: [{
        name: '首购率', type: 'line' as const,
        data: CONVERSION_TREND.map(d => d.首购率),
        itemStyle: { color: '#22c55e' }, lineStyle: { width: 2 }, symbol: 'circle', symbolSize: 4, smooth: true,
      }],
    })
    const c2 = initChart(purchasePriceRef.current!, {
      tooltip: { trigger: 'axis' },
      legend: { top: 0, right: 0, textStyle: { fontSize: 10, color: '#6b7280' }, itemWidth: 12, itemHeight: 8 },
      grid: { top: 28, left: 0, right: 16, bottom: 24, containLabel: true },
      xAxis: { type: 'category', data: AVG_PRICE_TREND.map(d => d.date), axisTick: { show: false }, axisLine: { show: false }, axisLabel: { fontSize: 10, color: '#9ca3af' } },
      yAxis: { type: 'value', splitLine: { lineStyle: { color: '#f3f4f6' } }, axisLabel: { fontSize: 10, color: '#9ca3af', formatter: '¥{value}' } },
      series: [{ name: '客单价', type: 'line' as const, data: AVG_PRICE_TREND.map(d => d.均价), itemStyle: { color: '#22c55e' }, lineStyle: { width: 2 }, symbol: 'circle', symbolSize: 4, smooth: true }],
    })
    const c3 = initChart(purchaseFirstTimeRef.current!, {
      tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' } },
      legend: { show: false },
      grid: { top: 8, left: 0, right: 16, bottom: 24, containLabel: true },
      xAxis: { type: 'category', data: FIRST_PURCHASE_TIME.map(d => d.label), axisTick: { show: false }, axisLine: { show: false }, axisLabel: { fontSize: 10, color: '#9ca3af' } },
      yAxis: { type: 'value', splitLine: { lineStyle: { color: '#f3f4f6' } }, axisLabel: { fontSize: 10, color: '#9ca3af', formatter: '{value}%' } },
      series: [{ type: 'bar', barMaxWidth: 36, data: FIRST_PURCHASE_TIME.map((d, i) => ({ value: d.value, itemStyle: { color: ['#22c55e', '#6366f1', '#3b82f6', '#f59e0b', '#94a3b8'][i], borderRadius: [4, 4, 0, 0] } })) }],
    })
    const c4 = initChart(purchaseDonutRef.current!, {
      tooltip: { trigger: 'item', formatter: '{b}: {c}%' },
      legend: { show: false },
      grid: { top: 8, left: 8, right: 8, bottom: 8, containLabel: true },
      series: [{ type: 'pie', radius: ['40%', '70%'], center: ['50%', '55%'], label: { show: false }, data: PURCHASE_DISTRIBUTION.map((d, i) => ({ name: d.name, value: d.value, itemStyle: { color: ['#6366f1', '#8b5cf6', '#3b82f6', '#22c55e', '#f59e0b'][i] } })) }],
    }, 200)
    const c5 = initChart(purchaseSourceRef.current!, {
      tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' } },
      legend: { show: false },
      grid: { top: 8, left: 0, right: 16, bottom: 24, containLabel: true },
      xAxis: { type: 'value', splitLine: { lineStyle: { color: '#f3f4f6' } }, axisLabel: { fontSize: 10, color: '#9ca3af', formatter: '{value}%' } },
      yAxis: { type: 'category', data: SOURCE_DATA.map(d => d.name).reverse(), axisTick: { show: false }, axisLine: { show: false }, axisLabel: { fontSize: 10, color: '#6b7280' } },
      series: [{ type: 'bar', barMaxWidth: 14, data: SOURCE_DATA.map((d, i) => ({ value: d.value, itemStyle: { color: ['#22c55e', '#6366f1', '#3b82f6', '#f59e0b', '#94a3b8'][i], borderRadius: [0, 4, 4, 0] } })) }],
    }, 160)
    return () => { dispose(c1); dispose(c2); dispose(c3); dispose(c4); dispose(c5) }
  }, [activeTab])

  // ── Repurchase ──
  useEffect(() => {
    if (activeTab !== 'repurchase') return
    const c1 = initChart(repurchaseTrendRef.current!, {
      tooltip: { trigger: 'axis' },
      legend: { top: 0, right: 0, textStyle: { fontSize: 10, color: '#6b7280' }, itemWidth: 12, itemHeight: 8 },
      grid: { top: 28, left: 0, right: 16, bottom: 24, containLabel: true },
      xAxis: { type: 'category', data: REPURCHASE_TREND.map(d => d.date), axisTick: { show: false }, axisLine: { show: false }, axisLabel: { fontSize: 10, color: '#9ca3af' } },
      yAxis: { type: 'value', splitLine: { lineStyle: { color: '#f3f4f6' } }, axisLabel: { fontSize: 10, color: '#9ca3af' } },
      series: [
        { name: '复购人数', type: 'bar' as const, data: REPURCHASE_TREND.map(d => d.复购人数), itemStyle: { color: '#f59e0b', borderRadius: [4, 4, 0, 0] }, barMaxWidth: 22 },
        { name: '复购率', type: 'line' as const, data: REPURCHASE_TREND.map(d => d.复购率), itemStyle: { color: '#ec4899' }, lineStyle: { width: 2 }, symbol: 'circle', symbolSize: 4, smooth: true },
      ],
    })
    const c2 = initChart(repurchaseIntervalRef.current!, {
      tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' } },
      legend: { show: false },
      grid: { top: 8, left: 0, right: 16, bottom: 24, containLabel: true },
      xAxis: { type: 'category', data: REPURCHASE_INTERVAL.map(d => d.label), axisTick: { show: false }, axisLine: { show: false }, axisLabel: { fontSize: 10, color: '#9ca3af' } },
      yAxis: { type: 'value', splitLine: { lineStyle: { color: '#f3f4f6' } }, axisLabel: { fontSize: 10, color: '#9ca3af', formatter: '{value}%' } },
      series: [{ type: 'bar', barMaxWidth: 36, data: REPURCHASE_INTERVAL.map((d, i) => ({ value: d.value, itemStyle: { color: ['#f59e0b', '#8b5cf6', '#3b82f6', '#22c55e', '#94a3b8'][i], borderRadius: [4, 4, 0, 0] } })) }],
    })
    const c3 = initChart(repurchaseSourceRef.current!, {
      tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' } },
      legend: { show: false },
      grid: { top: 8, left: 0, right: 16, bottom: 24, containLabel: true },
      xAxis: { type: 'value', splitLine: { lineStyle: { color: '#f3f4f6' } }, axisLabel: { fontSize: 10, color: '#9ca3af', formatter: '{value}%' } },
      yAxis: { type: 'category', data: SOURCE_DATA.map(d => d.name).reverse(), axisTick: { show: false }, axisLine: { show: false }, axisLabel: { fontSize: 10, color: '#6b7280' } },
      series: [{ type: 'bar', barMaxWidth: 14, data: SOURCE_DATA.map((d, i) => ({ value: d.value, itemStyle: { color: ['#f59e0b', '#6366f1', '#3b82f6', '#22c55e', '#94a3b8'][i], borderRadius: [0, 4, 4, 0] } })) }],
    }, 160)
    return () => { dispose(c1); dispose(c2); dispose(c3) }
  }, [activeTab])

  // ── Churn ──
  useEffect(() => {
    if (activeTab !== 'churn') return
    const c1 = initChart(churnTrendRef.current!, {
      tooltip: { trigger: 'axis' },
      legend: { top: 0, right: 0, textStyle: { fontSize: 10, color: '#6b7280' }, itemWidth: 12, itemHeight: 8 },
      grid: { top: 28, left: 0, right: 16, bottom: 24, containLabel: true },
      xAxis: { type: 'category', data: CHURN_TREND.map(d => d.date), axisTick: { show: false }, axisLine: { show: false }, axisLabel: { fontSize: 10, color: '#9ca3af' } },
      yAxis: { type: 'value', splitLine: { lineStyle: { color: '#f3f4f6' } }, axisLabel: { fontSize: 10, color: '#9ca3af' } },
      series: [
        { name: '流失人数', type: 'bar' as const, data: CHURN_TREND.map(d => d.流失人数), itemStyle: { color: '#ef4444', borderRadius: [4, 4, 0, 0] }, barMaxWidth: 22 },
        { name: '流失率', type: 'line' as const, data: CHURN_TREND.map(d => d.流失率), itemStyle: { color: '#ef4444' }, lineStyle: { width: 2 }, symbol: 'circle', symbolSize: 4, smooth: true },
        { name: '挽回率', type: 'line' as const, data: CHURN_TREND.map(d => d.挽回率), itemStyle: { color: '#22c55e' }, lineStyle: { width: 2 }, symbol: 'circle', symbolSize: 4, smooth: true },
      ],
    })
    const c2 = initChart(churnCityRef.current!, {
      tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' } },
      legend: { show: false },
      grid: { top: 8, left: 0, right: 16, bottom: 24, containLabel: true },
      xAxis: { type: 'value', splitLine: { lineStyle: { color: '#f3f4f6' } }, axisLabel: { fontSize: 10, color: '#9ca3af', formatter: '{value}%' } },
      yAxis: { type: 'category', data: CHURN_CITY.map(d => d.name).reverse(), axisTick: { show: false }, axisLine: { show: false }, axisLabel: { fontSize: 10, color: '#6b7280' } },
      series: [{ type: 'bar', barMaxWidth: 14, data: CHURN_CITY.map((d, i) => ({ value: d.value, itemStyle: { color: ['#ef4444', '#f87171', '#fca5a5', '#fecaca', '#fee2e2', '#fecaca', '#fee2e2'][i], borderRadius: [0, 4, 4, 0] } })) }],
    }, 180)
    const c3 = initChart(churnLevelRef.current!, {
      tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' } },
      legend: { show: false },
      grid: { top: 8, left: 0, right: 16, bottom: 24, containLabel: true },
      xAxis: { type: 'category', data: CHURN_LEVEL.map(d => d.name), axisTick: { show: false }, axisLine: { show: false }, axisLabel: { fontSize: 10, color: '#9ca3af' } },
      yAxis: { type: 'value', splitLine: { lineStyle: { color: '#f3f4f6' } }, axisLabel: { fontSize: 10, color: '#9ca3af', formatter: '{value}%' } },
      series: [{ type: 'bar', barMaxWidth: 40, data: CHURN_LEVEL.map((d, i) => ({ value: d.value, itemStyle: { color: ['#ef4444', '#f87171', '#fca5a5', '#fecaca'][i], borderRadius: [4, 4, 0, 0] } })) }],
    })
    return () => { dispose(c1); dispose(c2); dispose(c3) }
  }, [activeTab])

  // ── Renderers ──

  const renderOverview = () => (
    <div className="space-y-4">
      <MetricGrid>
        <MetricCard label="平均开口天数" value="4.2天" sub="从入域到首次开口" up change="0.3" />
        <MetricCard label="平均首购时长" value="18天" sub="从入域到首购" />
        <MetricCard label="平均复购周期" value="28天" sub="首购到复购" />
        <MetricCard label="整体转化率" value="44.8%" sub="开口→首购" up change="5.2%" />
      </MetricGrid>
      <ChartGrid>
        <ChartCard title="各阶段每日趋势" subtitle="堆叠柱状图 — 每日各阶段人数">
          <div ref={overviewStackRef} className="w-full" style={{ height: 240 }} />
        </ChartCard>
        <ChartCard title="核心指标趋势" subtitle="入域 / 开口 / 首购人数折线图">
          <div ref={overviewLineRef} className="w-full" style={{ height: 240 }} />
        </ChartCard>
      </ChartGrid>
      <ChartGrid>
        <ChartCard title="各阶段转化率趋势" subtitle="开口率 / 首购率 / 复购率">
          <div ref={overviewRateLineRef} className="w-full" style={{ height: 240 }} />
        </ChartCard>
        <ChartCard title="用户生命周期漏斗" subtitle="各阶段人数占比">
          <div ref={overviewFunnelRef} className="w-full" style={{ height: 260 }} />
        </ChartCard>
      </ChartGrid>
    </div>
  )

  const renderActive = () => (
    <div className="space-y-4">
      <MetricGrid>
        <MetricCard label="总开口人数" value="635" sub="本周累计" up change="12%" />
        <MetricCard label="日均开口人数" value="91" sub="近7日平均" up change="8.3%" />
        <MetricCard label="平均对话轮次" value="4.2轮" sub="人均对话轮数" up change="0.5" />
        <MetricCard label="平均开口天数" value="4.2天" sub="从入域到首次开口" />
      </MetricGrid>
      <ChartGrid>
        <ChartCard title="开口人数与开口率趋势" subtitle="每日开口人数及开口率">
          <div ref={activeTrendRef} className="w-full" style={{ height: 240 }} />
        </ChartCard>
        <ChartCard title="对话轮次分布" subtitle="开口用户对话轮次区间占比">
          <div ref={activeRoundsRef} className="w-full" style={{ height: 240 }} />
        </ChartCard>
      </ChartGrid>
      <ChartCard title="开口用户来源分布" subtitle="各渠道占比">
        <div ref={activeSourceRef} className="w-full" style={{ height: 160 }} />
      </ChartCard>
    </div>
  )

  const renderPurchase = () => (
    <div className="space-y-4">
      <MetricGrid>
        <MetricCard label="总首购人数" value="293" sub="本周累计" up change="15%" />
        <MetricCard label="平均客单价" value="¥328" sub="整体平均客单价" up change="8.6%" />
        <MetricCard label="平均首购时长" value="18天" sub="从入域到首购" />
        <MetricCard label="首购率" value="23.8%" sub="首购用户在开口用户中的占比" up change="2%" />
      </MetricGrid>
      <ChartGrid>
        <ChartCard title="首购率趋势" subtitle="每日首购率">
          <div ref={purchaseTrendRef} className="w-full" style={{ height: 240 }} />
        </ChartCard>
        <ChartCard title="客单价趋势" subtitle="每日首购用户平均订单金额">
          <div ref={purchasePriceRef} className="w-full" style={{ height: 240 }} />
        </ChartCard>
      </ChartGrid>
      <ChartGrid>
        <ChartCard title="首购时间分布" subtitle="从入域到首购的时间间隔">
          <div ref={purchaseFirstTimeRef} className="w-full" style={{ height: 240 }} />
        </ChartCard>
        <ChartCard title="购买商品分布" subtitle="Top 5 商品销量占比">
          <div className="flex gap-4">
            <div ref={purchaseDonutRef} className="w-1/2" style={{ height: 200 }} />
            <div className="flex w-1/2 flex-col justify-center gap-1.5 pr-2">
              {PURCHASE_DISTRIBUTION.map((d, i) => (
                <div key={d.name} className="flex items-center gap-1.5">
                  <span className="h-2 w-2 shrink-0 rounded-full" style={{ backgroundColor: ['#6366f1', '#8b5cf6', '#3b82f6', '#22c55e', '#f59e0b'][i] }} />
                  <span className="flex-1 truncate text-[10px] text-muted-foreground">{d.name}</span>
                  <span className="text-[10px] font-medium text-foreground">{d.value}%</span>
                </div>
              ))}
            </div>
          </div>
        </ChartCard>
      </ChartGrid>
      <ChartCard title="首购用户来源分布" subtitle="各渠道占比">
        <div ref={purchaseSourceRef} className="w-full" style={{ height: 160 }} />
      </ChartCard>
    </div>
  )

  const renderRepurchase = () => (
    <div className="space-y-4">
      <MetricGrid>
        <MetricCard label="总复购人数" value="102" sub="本周累计" up change="6.8%" />
        <MetricCard label="平均复购周期" value="28天" sub="首购到复购" />
        <MetricCard label="复购率" value="9.6%" sub="复购用户在首购用户中的占比" up change="0.5%" />
        <MetricCard label="复购客单价" value="¥341" sub="复购用户平均订单金额" up change="4.2%" />
      </MetricGrid>
      <ChartGrid>
        <ChartCard title="复购人数与复购率趋势" subtitle="每日复购人数及复购率">
          <div ref={repurchaseTrendRef} className="w-full" style={{ height: 240 }} />
        </ChartCard>
        <ChartCard title="复购周期分布" subtitle="首购到复购的时间间隔">
          <div ref={repurchaseIntervalRef} className="w-full" style={{ height: 240 }} />
        </ChartCard>
      </ChartGrid>
      <ChartCard title="复购用户来源分布" subtitle="各渠道占比">
        <div ref={repurchaseSourceRef} className="w-full" style={{ height: 160 }} />
      </ChartCard>
    </div>
  )

  const renderChurn = () => (
    <div className="space-y-4">
      <MetricGrid>
        <MetricCard label="总流失人数" value="155" sub="本周累计" up={false} change="5.3%" />
        <MetricCard label="流失率" value="4.9%" sub="流失用户在总用户中的占比" up={false} change="0.3%" />
        <MetricCard label="挽回率" value="12.3%" sub="已挽回流失用户的比例" up change="0.8%" />
        <MetricCard label="挽回收入" value="¥8,420" sub="挽回用户带来的收入" up change="3.2%" />
      </MetricGrid>
      <ChartGrid>
        <ChartCard title="流失人数与流失率趋势" subtitle="每日流失人数、流失率及挽回率">
          <div ref={churnTrendRef} className="w-full" style={{ height: 240 }} />
        </ChartCard>
        <ChartCard title="流失用户城市分布" subtitle="各城市占比">
          <div ref={churnCityRef} className="w-full" style={{ height: 180 }} />
        </ChartCard>
      </ChartGrid>
      <ChartCard title="流失用户等级分布" subtitle="各会员等级流失占比">
        <div ref={churnLevelRef} className="w-full" style={{ height: 240 }} />
      </ChartCard>
    </div>
  )

  const renderTimeRangeFilter = () => (
    <div className="flex items-center gap-1">
      {(['7d', '1m', '3m'] as QuickRange[]).map((r) => (
        <button
          key={r}
          type="button"
          onClick={() => handleQuickChange(r)}
          className={`rounded px-2 py-1 text-xs transition ${
            quickRange === r
              ? 'bg-primary text-primary-foreground'
              : 'text-muted-foreground hover:text-foreground'
          }`}
        >
          {QUICK_LABELS[r]}
        </button>
      ))}
      <div className="ml-2 flex items-center gap-1 border-l border-border/50 pl-2">
        <input
          type="date"
          value={startDate}
          onChange={(e) => handleStartChange(e.target.value)}
          className="rounded border border-border/70 bg-muted/30 px-1.5 py-1 text-xs text-foreground focus:border-primary focus:outline-none"
        />
        <span className="text-xs text-muted-foreground">至</span>
        <input
          type="date"
          value={endDate}
          onChange={(e) => handleEndChange(e.target.value)}
          className="rounded border border-border/70 bg-muted/30 px-1.5 py-1 text-xs text-foreground focus:border-primary focus:outline-none"
        />
      </div>
    </div>
  )

  return (
    <div className="space-y-4">
      <Tabs items={TABS} activeKey={activeTab} onChange={(key) => setActiveTab(key as TabKey)} />
      <div className="relative pt-10">
        <div className="absolute right-0 top-0 z-10">
          {renderTimeRangeFilter()}
        </div>
        {activeTab === 'overview' && renderOverview()}
        {activeTab === 'active' && renderActive()}
        {activeTab === 'purchase' && renderPurchase()}
        {activeTab === 'repurchase' && renderRepurchase()}
        {activeTab === 'churn' && renderChurn()}
      </div>
    </div>
  )
}

export default AnalyticsView
