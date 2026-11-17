<template>
  <div class="analysis-page">
    <header><div><h1>{{ titles[kind] }}</h1><p>从业务记录查看经营变化，点击指标或图表可查看对应明细。</p></div><el-button @click="load">刷新</el-button><el-button type="primary" :disabled="!report || loading" :loading="exporting" @click="download">导出当前明细</el-button></header>
    <section class="filters"><el-date-picker v-model="range" type="daterange" value-format="YYYY-MM-DD" start-placeholder="开始日期" end-placeholder="结束日期" :clearable="false" :shortcuts="shortcuts" :disabled-date="d => d > new Date()" @change="resetLoad"/><el-select v-model="departmentId" clearable placeholder="全部部门" @change="resetLoad"><el-option v-for="d in report?.filters.departments || []" :key="d.id" :label="d.label" :value="d.id"/></el-select><el-select v-model="ownerId" clearable filterable placeholder="全部负责人" @change="resetLoad"><el-option v-for="o in report?.filters.owners || []" :key="o.id" :label="o.label" :value="o.id"/></el-select></section>
    <el-alert v-if="error" :title="error" type="error" :closable="false" show-icon/>
    <main v-loading="loading">
      <template v-if="report">
        <div class="metrics"><button v-for="(m,i) in report.metrics" :key="i" :class="{active:metric===m.key}" @click="drillMetric(m.key)"><span>{{ m.label }}</span><strong>{{ format(m.value,m.format) }}</strong></button></div>
        <div class="charts"><section v-for="(c,i) in report.charts" :key="i"><h3>{{ c.title }}</h3><div v-if="c.rows.length" :ref="el=>chartEls[i]=el" class="chart"/><el-empty v-else description="所选范围暂无数据" :image-size="70"/></section></div>
        <section class="details"><div class="detail-title"><h3>业务明细 <small>{{ visible.length }} 条</small><el-tag v-if="group" style="margin-left:12px">{{groupValue}}</el-tag></h3><el-button v-if="metric || group" text type="primary" @click="clearDrill">清除明细筛选</el-button><span v-else>点击名称查看原始业务</span></div>
          <el-table :data="visible.slice((page-1)*15,page*15)" stripe row-key="_key" empty-text="当前范围暂无符合条件的数据">
            <el-table-column prop="type" label="类型" width="105"/><el-table-column label="客户 / 线索" min-width="220"><template #default="{row}"><el-link type="primary" @click="open(row)">{{row.name || '未填写'}}</el-link></template></el-table-column>
            <el-table-column v-for="c in columns[kind]" :key="c[0]" :prop="c[0]" :label="c[1]" :min-width="c[2] || 145" show-overflow-tooltip><template #default="{row}">{{ c[3] ? format(row[c[0]],'money') : text(row[c[0]]) }}</template></el-table-column>
          </el-table><el-pagination v-model:current-page="page" :total="visible.length" :page-size="15" layout="total, prev, pager, next"/>
        </section>
        <section class="notes"><strong>统计口径</strong><p v-for="note in report.notes" :key="note">{{note}}</p><small>统计范围 {{report.start}} 至 {{report.end}} · 更新于 {{text(report.generatedAt)}}</small></section>
      </template><el-empty v-else-if="!loading" description="暂无分析数据，可点击刷新重试"/>
    </main>
  </div>
</template>
<script setup>
import {ref,computed,onMounted,onBeforeUnmount,nextTick,watch} from 'vue'
import {useRouter} from 'vue-router'
import * as echarts from 'echarts'
import request from '@/utils/request'
import {ElMessage} from 'element-plus'
import {getUser} from '@/utils/auth'
import {hasPermission} from '@/utils/permission'
const props=defineProps({kind:{type:String,required:true}})
const router=useRouter(),titles={customer:'客户分析',follow:'客户跟进分析',funnel:'销售漏斗分析',payment:'销售与回款分析'}
const local=d=>`${d.getFullYear()}-${String(d.getMonth()+1).padStart(2,'0')}-${String(d.getDate()).padStart(2,'0')}`
const now=new Date(),range=ref([local(new Date(now.getFullYear(),now.getMonth(),1)),local(now)])
const shortcuts=['本月','本季度','本年'].map((text,i)=>({text,value:()=>{const d=new Date();return [new Date(d.getFullYear(),i===0?d.getMonth():i===1?Math.floor(d.getMonth()/3)*3:0,1),d]}}))
const departmentId=ref(),ownerId=ref(),report=ref(),loading=ref(false),exporting=ref(false),error=ref(''),metric=ref(''),group=ref(''),groupValue=ref(''),page=ref(1),chartEls=[]
let sequence=0,instances=[]
const columns={customer:[['department','当前部门'],['owner','当前负责人'],['level','等级',90],['vip','VIP资格',100],['eventAt','建档时间',170],['count','期间订单数',110],['net','期间订单当前净额',170,true],['last','最近确认订单',170]],follow:[['department','客户当前部门'],['owner','客户当前负责人'],['actor','实际执行人'],['method','方式',110],['content','沟通内容',230],['eventAt','实际跟进时间',170],['next','下次联系时间',170]],funnel:[['department','当前部门'],['owner','当前负责人'],['status','状态',110],['stage','当前阶段'],['link','转化关联',200],['eventAt','新建时间',170],['contactedAt','首次联系记录时间',170],['convertedAt','转化记录时间',170]],payment:[['orderNo','订单号',190],['department','当前部门'],['owner','当前负责人'],['eventAt','归期日期',170],['gross','原成交额',140,true],['returned','已验收退货',140,true],['net','当前净销售额',150,true],['received','实际回款',130,true],['refund','实际退款',130,true],['credit','冲减欠款',130,true],['outstanding','当前未收',130,true]]}
const visible=computed(()=> (report.value?.rows || []).filter(r=>!metric.value||r.keys.includes(metric.value)).filter(r=>!group.value||(Array.isArray(r[group.value])?r[group.value].includes(groupValue.value):String(r[group.value] || '未填写')===groupValue.value)).map((r,i)=>({...r,_key:i})))
const text=v=>v===null||v===undefined||v===''?'—':String(v).replace('T',' ').substring(0,500)
const format=(v,f)=>v===null||v===undefined||v===''?'—':f==='money'?'¥'+Number(v).toLocaleString('zh-CN',{minimumFractionDigits:2,maximumFractionDigits:2}):f==='percent'?Number(v).toFixed(1)+'%':Number(v).toLocaleString('zh-CN')
const params=()=>({start:range.value?.[0],end:range.value?.[1],departmentId:departmentId.value||undefined,ownerId:ownerId.value||undefined})
function clearDrill(){metric.value='';group.value='';groupValue.value='';page.value=1}
function resetLoad(){clearDrill();load()}
function drillMetric(key){metric.value=metric.value===key?'':key;group.value='';page.value=1}
async function load(){const source={customer:'customer',follow:'customer',funnel:'clue',payment:'order'}[props.kind];if(!hasPermission(getUser(),'data') || !hasPermission(getUser(),source)){report.value=null;dispose();error.value='当前账号没有此分析或来源数据的查看权限';return}const seq=++sequence;loading.value=true;error.value='';report.value=null;dispose();try{const r=await request.get(`/analytics/${props.kind}`,{params:params(),silent:true});if(seq!==sequence)return;report.value=r.data;clearDrill();await nextTick();draw()}catch(e){if(seq===sequence)error.value=e.response?.data?.message||'分析数据加载失败，请检查后重试'}finally{if(seq===sequence)loading.value=false}}
function dispose(){instances.forEach(i=>i.dispose());instances=[]}
function draw(){dispose();report.value?.charts.forEach((c,i)=>{if(!c.rows.length||!chartEls[i])return;const chart=echarts.init(chartEls[i]);instances.push(chart);const labels=c.rows.map(r=>r.label);chart.setOption(c.type==='funnel'?{tooltip:{trigger:'item'},series:[{type:'funnel',sort:'none',label:{formatter:'{b}：{c}'},data:c.rows.map(r=>({name:r.label,value:r.value}))}]}:{tooltip:{trigger:'axis'},grid:{left:65,right:20,bottom:85,top:20},xAxis:{type:'category',data:labels,axisLabel:{rotate:labels.length>6?35:0,overflow:'truncate',width:95}},yAxis:{type:'value',minInterval:1},dataZoom:labels.length>12?[{type:'slider',start:0,end:Math.min(100,1200/labels.length)}]:[],series:[{type:'bar',barMaxWidth:45,itemStyle:{color:'#409eff',borderRadius:[4,4,0,0]},data:c.rows.map(r=>r.value)}]});chart.on('click',e=>{metric.value='';group.value=c.field;groupValue.value=String(c.rows[e.dataIndex].key);page.value=1})})}
function resize(){instances.forEach(i=>i.resize())}
function open(r){router.push({path:r.path,query:r.orderId?{orderId:r.orderId,tab:'account'}:r.keyword&&r.path==='/clue/lead'?{keyword:r.keyword}:props.kind==='follow'?{tab:'follows'}:{}})}
async function download(){exporting.value=true;try{const blob=await request.get(`/analytics/${props.kind}/export`,{params:{...params(),metric:metric.value||undefined,group:group.value||undefined,value:group.value?groupValue.value:undefined},responseType:'blob'});if(blob.type.includes('json'))throw new Error('导出失败，请刷新后重试');const url=URL.createObjectURL(blob),a=document.createElement('a');a.href=url;a.download=`${titles[props.kind]}_${range.value.join('_')}.csv`;a.click();setTimeout(()=>URL.revokeObjectURL(url),1000)}catch(e){ElMessage.error(e.message||'导出失败')}finally{exporting.value=false}}
watch(()=>props.kind,resetLoad)
onMounted(()=>{load();window.addEventListener('resize',resize)})
onBeforeUnmount(()=>{sequence++;dispose();window.removeEventListener('resize',resize)})
</script>
<style scoped>
.analysis-page{color:#253247}header{display:flex;align-items:center;gap:12px;margin-bottom:24px}header>div{flex:1}h1{margin:0 0 12px;font-size:28px}header p,.detail-title span{color:#8793a6;margin:0}.filters{display:flex;gap:14px;flex-wrap:wrap;background:white;padding:20px;border-radius:12px;margin-bottom:20px}.filters .el-select{width:210px}.metrics{display:grid;grid-template-columns:repeat(auto-fit,minmax(180px,1fr));gap:16px;margin:20px 0}.metrics button{background:white;border:1px solid #e6eaf0;text-align:left;border-radius:12px;padding:22px;cursor:pointer;color:#7b889c}.metrics button.active{border-color:#409eff;background:#ecf5ff}.metrics strong{display:block;margin-top:15px;font-size:25px;color:#253247}.charts{display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:20px}.charts section,.details,.notes{background:white;border:1px solid #e6eaf0;border-radius:12px;padding:20px;margin-bottom:20px}.chart{height:320px}h3{margin:0 0 20px;font-size:17px}.detail-title{display:flex;align-items:center;justify-content:space-between}.detail-title small{font-weight:normal;color:#8793a6;margin-left:12px}.el-pagination{margin-top:18px;justify-content:flex-end}.notes{color:#6d7a8d;line-height:1.8}.notes p{margin:8px 0}@media(max-width:950px){.charts{grid-template-columns:1fr}header{flex-wrap:wrap}header>div{flex-basis:100%}}
</style>
