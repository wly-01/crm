export function returnAvailability(order,data,loading=false,error='') {
 if(error)return '可退商品读取失败，请刷新后重试。'
 if(loading || !data.rights)return '正在读取可退商品。'
 if(!data.rights.apply)return '当前角色没有申请退货权限。'
 if(order.status!=='已确认')return '只有已确认且实际发货的订单可以申请退货。'
 if(data.pending)return '该订单已有进行中的退货，请先处理完成后再申请。'
 const items=data.options||[]
 if(!items.some(p=>Number(p.shipped_quantity)>0))return '尚未登记发货，暂不可退货。'
 if(!items.some(p=>Number(p.shipped_quantity)>Number(p.claimed_quantity)))return '已发货商品已全部申请退货，暂无可退数量。'
 return ''
}
