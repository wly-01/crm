export const money = value => Number(value ?? 0).toFixed(2)
export function promotionRule(p) {
  if (p.type === 'DISCOUNT') return `适用商品打 ${Number((p.rate * 10).toFixed(3))} 折`
  if (p.type === 'FULL_REDUCTION') return `优惠后满 ¥${money(p.thresholdAmount)} 减 ¥${money(p.reduction)}${p.stackable ? '，可叠加商品或套餐优惠' : '，不可叠加'}`
  if (p.type === 'SPECIAL_PRICE') return `指定产品专享单价 ¥${money(p.specialPrice)}`
  return ''
}
export function scopeText(p, products) {
  const names = p.productIds.map(id => products.find(x => x.id === id)?.name || `产品 #${id}`)
  return [...names, ...p.categories.map(c => `分类：${c}`)].join('、') || '全部产品'
}
