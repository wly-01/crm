import assert from 'node:assert/strict'
import {trendOption,funnelOption,dashboardMoney} from '../src/utils/dashboard-charts.js'
const trend=trendOption({rows:[{date:'2026-11-01',gross:'123.45',net:'100.05'},{date:'2026-11-02',gross:0,net:0}]})
assert.deepEqual(trend.xAxis.data,['2026-11-01','2026-11-02'])
assert.deepEqual(trend.series[0].data,[123.45,0])
assert.deepEqual(trend.series[1].data,[100.05,0])
assert.equal(trend.yAxis.name,'元')
assert.equal(dashboardMoney('1234.50'),'1,234.50')
const funnel=funnelOption({rows:[{name:'新增线索',value:4},{name:'订单已确认',value:0}]})
assert.equal(funnel.series[0].sort,'none')
assert.equal(funnel.series[0].minSize,'0%')
assert.deepEqual(funnel.series[0].data,[{name:'新增线索',value:4},{name:'订单已确认',value:0}])
assert.deepEqual(trendOption({rows:[]}).series[0].data,[])
console.log('工作台图表检查通过：真实日期、金额精度、两类成交额、漏斗顺序及零值。')
