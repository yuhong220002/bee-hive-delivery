import { useEffect, useRef } from 'react'
import * as echarts from 'echarts'
import { initChart } from '../chartUtils'

export function DonutChart({
  data,
  colors,
  height = 200,
}: {
  data: { name: string; value: number }[]
  colors?: string[]
  height?: number
}) {
  const ref = useRef<HTMLDivElement>(null)

  useEffect(() => {
    if (!ref.current) return
    const chart = initChart(ref.current, {
      tooltip: { trigger: 'item', formatter: '{b}: {c}%' },
      legend: { show: false },
      grid: { top: 8, left: 8, right: 8, bottom: 8, containLabel: true },
      series: [{
        type: 'pie',
        radius: ['45%', '75%'],
        center: ['50%', '55%'],
        label: { show: false },
        data: data.map((d, i) => ({
          name: d.name,
          value: d.value,
          itemStyle: { color: colors ? colors[i % colors.length] : '#6366f1' },
        })),
      }],
    }, height)
    return () => { chart.dispose() }
  }, [data, colors, height])

  return <div ref={ref} className="w-full" />
}
