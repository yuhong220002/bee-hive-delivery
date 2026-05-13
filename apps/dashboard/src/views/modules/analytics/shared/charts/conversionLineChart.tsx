import { useEffect, useRef } from 'react'
import * as echarts from 'echarts'
import { initChart, baseXAxis, BASE_GRID } from '../chartUtils'

const RATE_COLORS: Record<string, string> = {
  开口率: '#3b82f6',
  首购率: '#22c55e',
  复购率: '#f59e0b',
}

type DataPoint = { date: string; [key: string]: number | string }

export function ConversionLineChart({
  data,
  series = ['开口率', '首购率', '复购率'] as string[],
  height = 240,
}: {
  data: DataPoint[]
  series?: string[]
  height?: number
}) {
  const ref = useRef<HTMLDivElement>(null)

  useEffect(() => {
    if (!ref.current) return
    const chart = initChart(ref.current, {
      tooltip: { trigger: 'axis' },
      legend: {
        top: 0, right: 0, textStyle: { fontSize: 10, color: '#6b7280' },
        itemWidth: 12, itemHeight: 8,
      },
      grid: BASE_GRID,
      xAxis: baseXAxis(data.map(d => d.date)),
      yAxis: {
        type: 'value',
        splitLine: { lineStyle: { color: '#f3f4f6' } },
        axisLabel: { fontSize: 10, color: '#9ca3af', formatter: '{value}%' },
      },
      series: series.map(name => ({
        name,
        type: 'line',
        data: data.map(d => d[name] as number),
        itemStyle: { color: RATE_COLORS[name] ?? '#6366f1' },
        lineStyle: { width: 2 },
        symbol: 'circle',
        symbolSize: 4,
        smooth: true,
      })),
    }, height)
    return () => { chart.dispose() }
  }, [data, series, height])

  return <div ref={ref} className="w-full" />
}
