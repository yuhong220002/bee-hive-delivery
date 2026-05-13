import { useEffect, useRef } from 'react'
import * as echarts from 'echarts'
import { initChart } from '../chartUtils'

export function HorizontalBarChart({
  data,
  colors,
  height = 160,
  valueSuffix = '',
}: {
  data: { name: string; value: number }[]
  colors?: string[]
  height?: number
  valueSuffix?: string
}) {
  const ref = useRef<HTMLDivElement>(null)

  useEffect(() => {
    if (!ref.current) return
    const chart = initChart(ref.current, {
      tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' } },
      legend: { show: false },
      grid: { top: 8, left: 0, right: 16, bottom: 24, containLabel: true },
      xAxis: {
        type: 'value',
        splitLine: { lineStyle: { color: '#f3f4f6' } },
        axisLabel: { fontSize: 10, color: '#9ca3af', formatter: (v: number) => `${v}${valueSuffix}` },
      },
      yAxis: {
        type: 'category',
        data: data.map(d => d.name).reverse(),
        axisTick: { show: false },
        axisLine: { show: false },
        axisLabel: { fontSize: 10, color: '#6b7280' },
      },
      series: [{
        type: 'bar',
        data: data.map((d, i) => ({
          value: d.value,
          itemStyle: {
            color: colors ? colors[i % colors.length] : '#6366f1',
            borderRadius: [0, 4, 4, 0],
          },
        })),
        barMaxWidth: 16,
      }],
    }, height)
    return () => { chart.dispose() }
  }, [data, colors, height, valueSuffix])

  return <div ref={ref} className="w-full" />
}
