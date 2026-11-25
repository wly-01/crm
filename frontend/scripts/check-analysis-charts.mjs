import assert from 'node:assert/strict'
import {buildAnalysisCharts, analysisChartOption, hasChartData} from '../src/utils/analysis-charts.js'

const customer = {rows:[
  {level:'A',vip:'VIP',owner:'甲',department:'一部',net:'100.20',keys:['stock','net']},
  {level:'B',vip:'普通客户',owner:'甲',department:'一部',net:'20.30',keys:['stock','net']},
  {level:'A',vip:'VIP',owner:'乙',department:'二部',net:'0',keys:['stock','net']}
]}
const charts=buildAnalysisCharts(customer,'customer')
assert.equal(charts.length,4)
assert.deepEqual(charts[0].rows.map(r=>[r.key,r.value]),[['A',2],['B',1]])
assert.equal(charts[3].rows[0].value,120.5)
assert.equal(charts[3].metric,'net')
assert.equal(analysisChartOption(charts[0]).series[0].type,'pie')
assert.equal(analysisChartOption(charts[3]).yAxis.inverse,true)

const payment={rows:[
  {day:'2026-11-02',name:'客户甲',owner:'甲',net:90,outstanding:40,received:0,refund:0,keys:['sales']},
  {day:'2026-11-01',name:'客户甲',owner:'甲',net:0,outstanding:0,received:50,refund:0,keys:['received']},
  {day:'2026-11-02',name:'客户甲',owner:'甲',net:0,outstanding:0,received:0,refund:10,keys:['refund']}
]}
const pc=buildAnalysisCharts(payment,'payment')
assert.equal(pc.length,5)
assert.deepEqual(pc[0].rows.map(r=>r.key),['2026-11-01','2026-11-02'])
assert.deepEqual(pc[0].series.map(s=>s.values),[[0,90],[50,0],[0,10]])
assert.equal(pc[3].rows[0].value,40)
assert.deepEqual(pc[0].series.map(s=>s.metric),['sales','received','refund'])

const funnel=buildAnalysisCharts({rows:[
  {owner:'甲',stage:'已成交',department:'一部',keys:['lead','contact','converted','order','confirmed']},
  {owner:'甲',stage:'新线索',department:'一部',keys:['lead']}
],charts:[{type:'funnel',rows:[{key:'lead',label:'新建线索',value:2},{key:'confirmed',label:'订单确认',value:1}]}]},'funnel')
assert.equal(funnel[1].rows.reduce((n,r)=>n+r.value,0),2)
assert.deepEqual(funnel[2].series.map(s=>s.values),[[2],[1],[1]])
assert.equal(funnel[0].field,'keys')

const follow=buildAnalysisCharts({rows:[
  {day:'2026-11-02',actor:'甲',method:'电话',name:'客户甲',department:'一部',keys:['follow']},
  {day:'2026-11-01',actor:'甲',method:'电话',name:'客户甲',department:'一部',keys:['follow']}
]},'follow')
assert.equal(follow.length,5)
assert.deepEqual(follow[0].rows.map(r=>r.key),['2026-11-01','2026-11-02'])
assert.equal(follow[2].rows[0].value,2)

for(const kind of ['customer','follow','payment','funnel']) {
  for(const chart of buildAnalysisCharts({rows:[],charts:[]},kind))assert.equal(hasChartData(chart),false)
}
// Rankings cap only the display; the source records and export scope stay intact.
const many={rows:Array.from({length:20},(_,i)=>({owner:`负责人${i}`,net:i,keys:['net']}))}
assert.equal(buildAnalysisCharts(many,'customer')[3].rows.length,12)
assert.equal(many.rows.length,20)
for(const c of [...charts,...pc,...funnel,...follow])assert.ok(analysisChartOption(c).series.length)
console.log('Passed: analytics totals, cohort stages, series drill keys, date ordering, empty data and top rankings')
