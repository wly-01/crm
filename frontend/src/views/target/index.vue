<template>
 <div class="page" v-loading="loading">
  <div class="overview-row"><div v-for="card in summary" :key="card.label" class="overview-card"><div class="ov-label">{{card.label}}</div><div class="ov-value">¥{{amount(card.target)}}</div><div class="ov-sub">已完成 ¥{{amount(card.actual)}} · {{percent(card.actual,card.target)}}%</div></div></div>
  <el-card shadow="never">
   <template #header><div class="card-head"><span>目标管理 · 按部门展示</span><el-button v-if="canManage" type="primary" @click="edit()">新增目标</el-button></div></template>
   <el-alert :title="'当前数据范围：'+scopeInfo.target" type="info" :closable="false" style="margin-bottom:12px"/><el-alert title="完成额按目标周期内确认的订单净成交额（扣已验收退货）统计，取消订单不计入；退货冲减原订单确认周期。顶部汇总统一按月度目标累计，避免月度、季度、年度目标重复相加。" type="info" :closable="false" show-icon/>
   <div class="toolbar"><el-date-picker v-model="month" type="month" value-format="YYYY-MM" placeholder="选择月份" :clearable="false"/><el-select v-model="period" style="width:120px"><el-option v-for="p in ['月度','季度','年度']" :key="p" :value="p" :label="p"/></el-select><el-select v-model="departmentId" clearable placeholder="全部销售部门" style="width:180px"><el-option v-for="d in departments" :key="d.id" :value="d.id" :label="d.name"/></el-select><el-input v-model="keyword" placeholder="搜索姓名 / 员工编号" clearable style="width:240px"/><el-button @click="load">刷新</el-button></div>
   <el-empty v-if="!groups.length" description="当前筛选条件下没有目标"/>
   <section v-for="group in groups" :key="group.id" class="department-group">
    <div class="group-head"><strong>{{group.name}}</strong><span>{{group.rows.length}} 人 · 目标 ¥{{amount(group.target)}} · 已完成 ¥{{amount(group.actual)}}</span></div>
    <el-table :data="group.rows" stripe>
     <el-table-column prop="employee_no" label="员工编号" width="120"/><el-table-column prop="employee_name" label="销售人员" width="120"/><el-table-column prop="name" label="目标名称" min-width="200"/>
     <el-table-column label="目标金额" width="130"><template #default="{row}"><span class="amount">¥{{amount(row.amount)}}</span></template></el-table-column>
     <el-table-column label="已完成" width="130"><template #default="{row}">¥{{amount(row.actual)}}</template></el-table-column>
     <el-table-column label="完成进度" min-width="180"><template #default="{row}"><el-progress :percentage="Math.min(100,percent(row.actual,row.amount))" :format="()=>percent(row.actual,row.amount)+'%'" :color="Number(row.actual)>=Number(row.amount)?'#67c23a':'#409eff'"/></template></el-table-column>
     <el-table-column prop="start_date" label="开始日期" width="120" :formatter="dateCell"/><el-table-column prop="end_date" label="截止日期" width="120" :formatter="dateCell"/>
     <el-table-column v-if="canManage" label="操作" width="120" fixed="right"><template #default="{row}"><el-button link type="primary" @click="edit(row)">编辑</el-button><el-button link type="danger" @click="remove(row)">删除</el-button></template></el-table-column>
    </el-table>
   </section>
  </el-card>
  <el-dialog v-model="visible" :title="form.id?'编辑目标':'新增目标'" width="580px">
   <el-form label-width="100px">
    <el-form-item label="归属部门" required><el-select v-model="form.departmentId" style="width:100%" @change="form.employeeId=null"><el-option v-for="d in departments" :key="d.id" :value="d.id" :label="d.name"/></el-select></el-form-item>
    <el-form-item label="销售人员" required><el-select v-model="form.employeeId" filterable style="width:100%"><el-option v-for="e in staff.filter(e=>e.department_id===form.departmentId)" :key="e.id" :value="e.id" :label="e.name+'（'+e.employee_no+'）'"/></el-select></el-form-item>
    <el-form-item label="目标名称" required><el-input v-model="form.name" maxlength="150"/></el-form-item>
    <el-form-item label="周期" required><el-select v-model="form.period"><el-option v-for="p in ['月度','季度','年度']" :key="p" :value="p" :label="p"/></el-select></el-form-item>
    <el-form-item label="开始月份" required><el-date-picker v-model="form.startDate" type="month" value-format="YYYY-MM-01" :clearable="false"/></el-form-item>
    <p class="hint">季度目标从1、4、7、10月开始；年度目标从1月开始，截止日期自动计算。</p>
    <el-form-item label="目标金额（元）" required><el-input-number v-model="form.amount" :min="0.01" :max="999999999999.99" :precision="2" :step="10000" style="width:100%"/></el-form-item>
   </el-form><template #footer><el-button @click="visible=false">取消</el-button><el-button type="primary" :loading="saving" @click="save">保存</el-button></template>
  </el-dialog>
 </div>
</template>
<script setup>
import {dateCell} from '@/utils/date-time'
import {ref,reactive,computed,onMounted} from 'vue'
import {ElMessage,ElMessageBox} from 'element-plus'
import request from '@/utils/request'
const scopeInfo=ref({target:'正在读取'})
const targets=ref([]),staff=ref([]),canManage=ref(false),month=ref(''),period=ref('月度'),departmentId=ref(null),keyword=ref(''),loading=ref(false),visible=ref(false),saving=ref(false),form=reactive({})
const amount=n=>Number(n||0).toLocaleString('zh-CN',{minimumFractionDigits:2,maximumFractionDigits:2})
const percent=(actual,target)=>Number(target)>0?Number((Number(actual)/Number(target)*100).toFixed(1)):0
const departments=computed(()=>[...new Map([...targets.value.map(e=>[e.department_id,{id:e.department_id,name:e.department}]),...staff.value.map(e=>[e.department_id,{id:e.department_id,name:e.department}])]).values()])
const filtered=computed(()=>targets.value.filter(t=>t.period===period.value && t.start_date.slice(0,7)<=month.value && t.end_date.slice(0,7)>=month.value && (!departmentId.value || t.department_id===departmentId.value) && (!keyword.value || (t.employee_name+t.employee_no).includes(keyword.value))))
const groups=computed(()=>departments.value.map(d=>{const rows=filtered.value.filter(t=>t.department_id===d.id);return {...d,rows,target:rows.reduce((n,t)=>n+Number(t.amount),0),actual:rows.reduce((n,t)=>n+Number(t.actual),0)}}).filter(d=>d.rows.length))
const summary=computed(()=>{
 const year=month.value.slice(0,4),m=Number(month.value.slice(5,7)),q=Math.floor((m-1)/3)
 const rows=targets.value.filter(t=>t.period==='月度' && t.start_date.startsWith(year) && (!departmentId.value || t.department_id===departmentId.value))
 return [{label:year+'年度累计目标（月度口径）',rows},{label:'所选季度目标（月度口径）',rows:rows.filter(t=>Math.floor((Number(t.start_date.slice(5,7))-1)/3)===q)},{label:'所选月份目标',rows:rows.filter(t=>t.start_date.slice(0,7)===month.value)}].map(c=>({...c,target:c.rows.reduce((n,t)=>n+Number(t.amount),0),actual:c.rows.reduce((n,t)=>n+Number(t.actual),0)}))
})
async function load(){loading.value=true;try{const data=(await request.get('/targets')).data;targets.value=data.targets;staff.value=data.staff;canManage.value=data.canManage;if(!month.value)month.value=data.today.slice(0,7)}finally{loading.value=false}}
function edit(row){Object.assign(form,row?{id:row.id,departmentId:row.department_id,employeeId:row.employee_id,name:row.name,period:row.period,startDate:row.start_date,amount:Number(row.amount)}:{id:null,departmentId:departmentId.value,employeeId:null,name:month.value.replace('-','年')+'月个人销售目标',period:'月度',startDate:month.value+'-01',amount:80000});visible.value=true}
async function save(){saving.value=true;try{await request[form.id?'put':'post']('/targets'+(form.id?'/'+form.id:''),form);visible.value=false;ElMessage.success('目标已保存');await load()}finally{saving.value=false}}
async function remove(row){try{await ElMessageBox.confirm('删除 '+row.employee_name+' 的目标“'+row.name+'”？','删除目标')}catch{return}await request.delete('/targets/'+row.id);ElMessage.success('目标已删除');load()}
onMounted(async()=>{scopeInfo.value=(await request.get('/data-scope')).data;await load()})
</script>
<style scoped>
.overview-row{display:grid;grid-template-columns:repeat(3,1fr);gap:16px;margin-bottom:20px}.overview-card{background:#fff;border-radius:8px;padding:24px}.ov-label,.hint{color:#909399;font-size:13px}.ov-value{font-size:28px;font-weight:700;margin:12px 0}.ov-sub{color:#67c23a;font-size:13px}.toolbar{display:flex;gap:12px;flex-wrap:wrap;margin:20px 0}.card-head,.group-head{display:flex;justify-content:space-between;align-items:center;gap:16px}.card-head{font-weight:600}.department-group{margin-top:24px}.group-head{background:#f5f7fa;padding:16px;margin-bottom:10px}.group-head span{font-size:13px;color:#606266}.amount{color:#f56c6c;font-weight:600}.hint{margin:0 0 20px 100px}@media(max-width:1000px){.overview-row{grid-template-columns:1fr}}
</style>
