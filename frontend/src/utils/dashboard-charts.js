export const dashboardMoney = value => Number(value || 0).toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })

export function trendOption(trend) {
  const rows = trend.rows || []
  return {
    legend: { data: ['原成交额', '净销售额'], top: 0 },
    tooltip: { trigger: 'axis', valueFormatter: value => '¥' + dashboardMoney(value) },
    grid: { left: 70, right: 20, top: 50, bottom: rows.length > 31 ? 80 : 35 },
    xAxis: { type: 'category', data: rows.map(row => row.date), axisLabel: { hideOverlap: true } },
    yAxis: { type: 'value', name: '元', min: 0 },
    dataZoom: rows.length > 31 ? [{ type: 'slider', start: 0, end: 100 }] : [],
    series: [
      { name: '原成交额', type: 'line', data: rows.map(row => Number(row.gross)), symbolSize: 5, itemStyle: { color: '#409eff' } },
      { name: '净销售额', type: 'line', data: rows.map(row => Number(row.net)), symbolSize: 5, itemStyle: { color: '#67c23a' } }
    ]
  }
}

export function funnelOption(funnel) {
  return {
    tooltip: { trigger: 'item', formatter: '{b}：{c} 条线索' },
    series: [{
      type: 'funnel', sort: 'none', left: '12%', top: 12, bottom: 12, width: '76%',
      minSize: '0%', maxSize: '100%', gap: 4,
      label: { position: 'inside', formatter: '{b}：{c}', color: '#fff' },
      labelLayout: { hideOverlap: true },
      data: (funnel.rows || []).map(row => ({ name: row.name, value: Number(row.value) }))
    }]
  }
}
