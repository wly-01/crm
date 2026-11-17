export function createActions(user) {
  if (!user || user.handoverOnly) return []
  const roles = user.roleCodes || []
  const admin = roles.includes('ROLE_ADMIN')
  const has = module => admin || user.permissions?.includes(module)
  const actions = []
  if (has('clue') && (admin || roles.includes('ROLE_OPERATOR'))) actions.push({ label: '新建线索', path: '/clue/lead' })
  const commercial = admin || roles.some(r => ['ROLE_OPERATOR', 'ROLE_SALESPERSON', 'ROLE_SALES', 'ROLE_SALES_MANAGER', 'ROLE_SALES_DIRECTOR', 'ROLE_ORDER_SPECIALIST'].includes(r))
  if (has('customer') && commercial) actions.push({ label: '新增客户', path: '/customer/list' })
  if (has('order') && commercial) actions.push({ label: '新建订单', path: '/order/sales' })
  return actions
}

export function quarterGoal(data) {
  const today = String(data.today || '')
  if (!/^\d{4}-\d{2}-\d{2}$/.test(today)) return null
  const quarter = Math.floor((Number(today.slice(5, 7)) - 1) / 3) + 1
  const quarterStart = `${today.slice(0, 4)}-${String((quarter - 1) * 3 + 1).padStart(2, '0')}-01`
  const nextQuarter = quarter === 4 ? `${Number(today.slice(0, 4)) + 1}-01-01` : `${today.slice(0, 4)}-${String(quarter * 3 + 1).padStart(2, '0')}-01`
  const targets = data.targets || []
  const quarterly = targets.filter(t => t.period === '季度' && String(t.start_date).slice(0, 10) <= today && String(t.end_date).slice(0, 10) >= today)
  const monthly = targets.filter(t => t.period === '月度' && String(t.start_date).slice(0, 10) >= quarterStart && String(t.start_date).slice(0, 10) < nextQuarter)
  const rows = quarterly.length ? quarterly : monthly
  const basis = quarterly.length ? '季度目标' : monthly.length ? '月度目标汇总（仅含已设置月份）' : ''
  const target = rows.reduce((sum, row) => sum + Number(row.amount || 0), 0)
  const actual = rows.reduce((sum, row) => sum + Number(row.actual || 0), 0)
  return { title: `${today.slice(0, 4)} Q${quarter} 业绩目标`, basis, target, actual, percent: target > 0 ? actual / target * 100 : null }
}
