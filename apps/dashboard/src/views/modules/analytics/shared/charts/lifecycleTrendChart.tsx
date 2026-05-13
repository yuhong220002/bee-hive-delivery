import { useEffect, useRef } from 'react'
import * as echarts from 'echarts'
import { initChart, baseXAxis, baseYAxis, BASE_GRID } from '../chartUtils'

const STAGE_COLORS: Record<string, string> = {
  入域: '#6366f1',
  激活: '#8b5cf6',
  开口: '#3b82f6',
  首购: '#22c55e',
  复购: '#f59e0b',
  裂变: '#ec4899',
}

const STAGES = ['入域', '激活', '开口', '首购', '复购', '裂变']

type DataPoint = { [key: string]: number | string }

export function LifecycleTrendChart({
  data,
  height = 240,
}: {
  data: DataPoint[]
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
      xAxis: baseXAxis(data.map(d => String(d.date))),
      yAxis: baseYAxis(),
      series: STAGES.map(stage => ({
        name: stage,
        type: 'bar',
        stack: 'total',
        data: data.map(d => d[stage] as number),
        itemStyle: { color: STAGE_COLORS[stage], borderRadius: [0, 0, 0, 0] },
        barMaxWidth: 20,
      })),
    }, height)
    return () => { chart.dispose() }
  }, [data, height])

  return <div ref={ref} className="w-full" />
}
