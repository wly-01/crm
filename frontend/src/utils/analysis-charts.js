// All series are derived from the permission-filtered analytics response.
const value = n => Number.isFinite(Number(n)) ? Number(n) : 0
const label = v => v === null || v === undefined || v === '' ? '未填写' : String(v)
const hasKey = (r, key) => !key || r.keys?.includes(key)
const colors = ['#409eff', '#21b899', '#f3ac45', '#7c83ee', '#e97887', '#54b9d1']

function aggregate(rows, field, amount = '', metric = '') {
  const groups = new Map()
  for (const r of rows.filter(r => hasKey(r, metric))) {
    const key = label(r[field])
    groups.set(key, (groups.get(key) || 0) + (amount ? value(r[amount]) : 1))
  }
  return [...groups].map(([key, n]) => ({ key, label: key, value: n }))
}

function chart(rows, field, title, type, { amount = '', metric = '', caption = '', limit = 0 } = {}) {
  let groups = aggregate(rows, field, amount, metric)
  groups.sort(type === 'line' ? (a, b) => a.key.localeCompare(b.key) : (a, b) => b.value - a.value)
  const count = groups.length
  if (limit) groups = groups.slice(0, limit)
  return { title, field, type, rows: groups, metric, format: amount ? 'money' : 'number',
    caption: caption + (limit && count > limit ? ` · 展示前 ${limit} 项，共 ${count} 项` : '') }
}

function grouped(rows, field, title, definitions, caption) {
  const groups = [...new Set(rows.map(r => label(r[field])))].sort()
  const series = definitions.map(([name, amount, metric]) => {
    const totals = new Map(aggregate(rows, field, amount, metric).map(r => [r.key, r.value]))
    return { name, metric, values: groups.map(k => totals.get(k) || 0) }
  })
  return { title, caption, field, type: field === 'day' ? 'multiLine' : 'groupedBar',
    format: definitions.some(d => d[1]) ? 'money' : 'number', series,
    rows: groups.map((key, i) => ({ key, label: key, value: series.reduce((n, s) => n + Math.abs(s.values[i]), 0) })) }
}

export function buildAnalysisCharts(report, kind) {
  const rows = report?.rows || []
  if (!report) return []
  if (kind === 'customer') return [
    chart(rows, 'level', '客户等级分布', 'donut', { caption: '当前范围内客户数量与占比' }),
    chart(rows, 'vip', 'VIP 客户构成', 'donut', { caption: '当前 VIP 资格，不代表历史资格' }),
    chart(rows, 'department', '部门客户分布', 'bar', { caption: '按客户当前归属部门统计' }),
    chart(rows, 'owner', '负责人净销售额排行', 'horizontalBar', { amount: 'net', metric: 'net', limit: 12, caption: '期间订单当前净额，已扣除验收退货' })
  ]
  if (kind === 'follow') return [
    chart(rows, 'day', '每日跟进趋势', 'line', { caption: '按实际跟进日期统计，有记录的日期展示为数据点' }),
    chart(rows, 'method', '跟进方式分布', 'donut', { caption: '实际跟进次数与方式占比' }),
    chart(rows, 'actor', '执行人跟进排行', 'horizontalBar', { limit: 12, caption: '按实际执行人统计，缺失记录显示为未填写' }),
    chart(rows, 'department', '部门跟进次数', 'bar', { caption: '按客户当前归属部门统计' }),
    chart(rows, 'name', '客户跟进频次排行', 'horizontalBar', { limit: 12, caption: '期间实际跟进次数，点击查看对应记录' })
  ]
  if (kind === 'funnel') return [
    { ...(report.charts || []).find(c => c.type === 'funnel'), title: '同批线索转化漏斗', type: 'funnel', field: 'keys',
      rows: (report.charts || []).find(c => c.type === 'funnel')?.rows || [], caption: '各阶段为累计包含关系，不是可相加的独立数量' },
    chart(rows, 'stage', '线索当前阶段分布', 'donut', { caption: '每条线索仅计入当前所处的一个阶段' }),
    grouped(rows, 'owner', '负责人线索转化对比', [['新建线索', '', 'lead'], ['转为客户', '', 'converted'], ['订单确认', '', 'confirmed']], '同一批新建线索的当前转化结果；点击图例切换系列'),
    chart(rows, 'department', '部门新建线索分布', 'bar', { metric: 'lead', caption: '所选期间新建线索，按当前部门统计' })
  ]
  if (kind === 'payment') return [
    grouped(rows, 'day', '销售、回款与退款趋势', [['当前净销售额', 'net', 'sales'], ['实际回款', 'received', 'received'], ['实际退款', 'refund', 'refund']], '销售按确认日、回款按收款日、退款按登记日；可能涉及不同批次订单'),
    chart(rows, 'name', '客户净销售额排行', 'horizontalBar', { amount: 'net', metric: 'sales', limit: 12, caption: '期间确认订单的当前净销售额' }),
    grouped(rows, 'owner', '负责人销售与资金对比', [['当前净销售额', 'net', 'sales'], ['实际回款', 'received', 'received'], ['实际退款', 'refund', 'refund']], '归期分别统计，销售额与回款额不能直接视为同批订单的回款率'),
    chart(rows, 'name', '客户当前未收排行', 'horizontalBar', { amount: 'outstanding', metric: 'sales', limit: 12, caption: '仅包含期间确认订单的当前未收，不是全部历史欠款' }),
    chart(rows, 'day', '每日实际回款', 'bar', { amount: 'received', metric: 'received', caption: '按实际收款日期统计，可包含以前期间订单' })
  ]
  return []
}

export const hasChartData = c => c.rows.some(r => value(r.value) !== 0)

export function analysisChartOption(c) {
  const money = c.format === 'money'
  const number = n => `${money ? '¥' : ''}${value(n).toLocaleString('zh-CN', { maximumFractionDigits: money ? 2 : 0 })}`
  const base = { color: colors, animationDuration: 350, aria: { enabled: true },
    textStyle: { fontFamily: 'Microsoft YaHei, sans-serif', color: '#6d7a8d' } }
  if (c.type === 'donut') return { ...base, tooltip: { trigger: 'item', valueFormatter: number },
    legend: { type: 'scroll', bottom: 0 }, series: [{ type: 'pie', radius: ['42%', '67%'], center: ['50%', '43%'],
      avoidLabelOverlap: true, label: { formatter: '{b}\n{d}%', fontSize: 12 },
      itemStyle: { borderColor: '#fff', borderWidth: 3, borderRadius: 5 },
      data: c.rows.map(r => ({ name: r.label, value: r.value })) }] }
  if (c.type === 'funnel') return { ...base, tooltip: { trigger: 'item', valueFormatter: number },
    series: [{ type: 'funnel', sort: 'none', left: '12%', right: '12%', top: 10, bottom: 15, gap: 5,
      minSize: '12%', label: { position: 'inside', formatter: '{b}：{c}', color: '#fff' },
      data: c.rows.map(r => ({ name: r.label, value: r.value })) }] }
  const horizontal = c.type === 'horizontalBar'
  const line = c.type === 'line' || c.type === 'multiLine'
  const multi = !!c.series
  const categories = { type: 'category', data: c.rows.map(r => r.label),
    axisTick: { show: false }, axisLine: { lineStyle: { color: '#e6eaf0' } },
    axisLabel: { rotate: !horizontal && c.rows.length > 6 ? 30 : 0, overflow: 'truncate', width: horizontal ? 125 : 90 } }
  const numeric = { type: 'value', ...(money ? {} : { minInterval: 1 }),
    axisLabel: { formatter: n => Math.abs(n) >= 10000 ? `${n / 10000}万` : n }, splitLine: { lineStyle: { color: '#eef1f6', type: 'dashed' } } }
  const definitions = c.series || [{ name: c.title, values: c.rows.map(r => r.value) }]
  return { ...base, tooltip: { trigger: 'axis', axisPointer: { type: line ? 'line' : 'shadow' }, valueFormatter: number },
    legend: multi ? { type: 'scroll', top: 0 } : undefined,
    grid: { containLabel: true, left: 12, right: 25, top: multi ? 45 : 20, bottom: c.rows.length > 12 && !horizontal ? 65 : 25 },
    xAxis: horizontal ? numeric : categories, yAxis: horizontal ? { ...categories, inverse: true } : numeric,
    dataZoom: c.rows.length > 12 && !horizontal ? [{ type: 'inside' }, { type: 'slider', bottom: 0, height: 18, start: 0, end: Math.min(100, 1200 / c.rows.length) }] : [],
    series: definitions.map((s, i) => ({ name: s.name, type: line ? 'line' : 'bar', data: s.values,
      barMaxWidth: multi ? 22 : 36, symbolSize: 6, smooth: false,
      ...(line && !multi ? { areaStyle: { opacity: 0.1 } } : {}),
      itemStyle: { color: colors[i % colors.length], borderRadius: line ? undefined : horizontal ? [0, 4, 4, 0] : [4, 4, 0, 0] } })) }
}
