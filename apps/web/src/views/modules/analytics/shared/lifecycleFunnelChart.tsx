import { useEffect, useRef } from 'react'
import { useNavigate } from 'react-router-dom'
import { initChart } from './chartUtils'

const STAGES = [
  { name: '入域', value: 24473, path: null },
  { name: '激活', value: 18640, path: null },
  { name: '开口', value: 8642, path: '/analytics/active' },
  { name: '首购', value: 3842, path: '/analytics/purchase' },
  { name: '复购', value: 1286, path: '/analytics/repurchase' },
  { name: '裂变', value: 526, path: '/analytics/referral' },
]

const COLORS = ['#6366f1', '#8b5cf6', '#3b82f6', '#22c55e', '#f59e0b', '#ec4899']

export function LifecycleFunnelChart() {
  const navigate = useNavigate()
  const chartRef = useRef<HTMLDivElement>(null)

  useEffect(() => {
    if (!chartRef.current) return
    // eslint-disable-next-line @typescript-eslint/no-explicit-any
    const chart = initChart(chartRef.current, {
      tooltip: { trigger: 'item' as const },
      legend: { show: false },
      grid: { top: 0, left: 0, right: 0, bottom: 0 },
      series: [{
        type: 'funnel',
        left: '50%',
        top: 20,
        bottom: 20,
        width: '60%',
        min: 0,
        max: STAGES[0].value,
        minSize: '30%',
        maxSize: '100%',
        gap: 4,
        label: {
          show: true,
          position: 'inside' as const,
          // eslint-disable-next-line @typescript-eslint/no-explicit-any
          formatter: ((params: any) => `${params.name}\n${params.value.toLocaleString()}`) as any,
          fontSize: 11,
          color: '#fff',
        },
        itemStyle: {
          borderColor: '#fff',
          borderWidth: 2,
        },
        data: STAGES.map((s, i) => ({ name: s.name, value: s.value, itemStyle: { color: COLORS[i] } })),
      }],
    }, 260)

    // eslint-disable-next-line @typescript-eslint/no-explicit-any
    chart.on('click', (params: any) => {
      const stage = STAGES[params.dataIndex]
      if (stage.path) navigate(stage.path)
    })

    return () => { chart.dispose() }
  }, [navigate])

  return <div ref={chartRef} className="w-full" />
}
