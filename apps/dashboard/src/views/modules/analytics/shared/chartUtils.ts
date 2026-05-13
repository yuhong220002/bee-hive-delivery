import * as echarts from 'echarts'

export function initChart(
  el: HTMLDivElement,
  option: echarts.EChartsOption,
  height = 240
) {
  const chart = echarts.init(el)
  chart.setOption({ ...option, backgroundColor: 'transparent' })
  chart.resize({ height })
  return chart
}

export const BASE_GRID = { top: 28, left: 0, right: 16, bottom: 24, containLabel: true }
export const BASE_GRID_NO_RIGHT = { top: 28, left: 0, right: 0, bottom: 24, containLabel: true }
export const BASE_TEXT_STYLE = { fontSize: 10, color: '#9ca3af' }
export const BASE_AXIS_LINE_STYLE = { show: false }
export const BASE_AXIS_TICK_STYLE = { show: false }

export function baseXAxis(data: string[]) {
  return {
    type: 'category' as const,
    data,
    axisTick: BASE_AXIS_TICK_STYLE,
    axisLine: BASE_AXIS_LINE_STYLE,
    axisLabel: { ...BASE_TEXT_STYLE },
  }
}

export function baseYAxis(suffix = '') {
  return {
    type: 'value' as const,
    splitLine: { lineStyle: { color: '#f3f4f6' } },
    axisLabel: { ...BASE_TEXT_STYLE, formatter: suffix ? `{value}${suffix}` : '{value}' },
  }
}
