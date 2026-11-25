<template>
 <div class="business-page" v-loading="loading">
  <BusinessHeader :title="data?.customer.name || '客户详情'" description="集中查看客户档案、采购历史、联系人、沟通记录和补货计划。"><el-button @click="router.push('/customer/list')">返回客户列表</el-button><el-button @click="load">刷新</el-button><el-button v-if="data?.canWrite" type="primary" @click="followVisible=true">记录跟进</el-button></BusinessHeader>
  <template v-if="data">
   <div class="business-stat-grid"><div class="business-stat"><div class="business-stat-label">净成交（已确认订单）</div><div class="business-stat-value">¥{{money(data.summary.confirmedAmount)}}</div></div><div class="business-stat"><div class="business-stat-label">已确认订单</div><div class="business-stat-value">{{data.summary.confirmedOrders}} 单</div></div><div class="business-stat"><div class="business-stat-label">最近采购</div><div class="business-stat-value date-value">{{date(data.summary.lastPurchase)}}</div></div><div class="business-stat"><div class="business-stat-label">客户权益</div><div class="business-stat-value"><el-tag :type="data.customer.vip?'warning':'info'">{{data.customer.vip?'VIP客户':'普通客户'}}</el-tag></div></div></div>
   <el-card shadow="never"><el-tabs v-model="tab">
    <el-tab-pane label="客户价格" name="prices" lazy><CustomerPrices :customer-id="route.params.id"/></el-tab-pane><el-tab-pane label="信用与账期" name="credit" lazy><CustomerCredit :customer-id="route.params.id"/></el-tab-pane>
    <el-tab-pane label="客户档案" name="profile"><el-descriptions :column="2" border><el-descriptions-item v-for="(label,key) in profileFields" :key="key" :label="label">{{data.customer[key] || '—'}}</el-descriptions-item></el-descriptions><p class="workspace-note">历史订单价格和优惠保持当时快照；VIP权益可在“优惠与套餐”中管理。</p></el-tab-pane>
    <el-tab-pane :label="'采购订单（'+data.orders.length+'）'" name="orders"><el-alert title="统计仅计算已确认订单，减去已验收退货金额；草稿及已取消订单不计入。" type="info" :closable="false"/><el-table :data="data.orders" stripe><el-table-column prop="order_no" label="订单编号" min-width="220"/><el-table-column prop="status" label="状态" width="100"/><el-table-column label="原价"><template #default="{row}">¥{{money(row.original_amount)}}</template></el-table-column><el-table-column label="优惠"><template #default="{row}">¥{{money(row.discount_amount)}}</template></el-table-column><el-table-column label="原成交金额"><template #default="{row}">¥{{money(row.payable_amount)}}</template></el-table-column><el-table-column label="退货减免"><template #default="{row}">¥{{money(row.returned_amount)}}</template></el-table-column><el-table-column label="剩余应收"><template #default="{row}">¥{{money(row.outstanding_amount)}}</template></el-table-column><el-table-column label="确认日期"><template #default="{row}">{{date(row.confirmed_at)}}</template></el-table-column></el-table>
     <el-divider>已采购产品</el-divider><el-table :data="data.purchased"><el-table-column prop="product_name" label="产品" min-width="200"/><el-table-column prop="quantity" label="净采购数量"/><el-table-column label="净成交金额"><template #default="{row}">¥{{money(row.purchased_amount)}}</template></el-table-column><el-table-column label="最近采购"><template #default="{row}">{{date(row.last_purchase)}}</template></el-table-column><el-table-column v-if="data.canWrite" label="操作"><template #default="{row}"><el-button link type="primary" @click="editPlan(null,row.product_id)">设置复购计划</el-button></template></el-table-column></el-table>
    </el-tab-pane>
    <el-tab-pane :label="'跟进记录（'+data.follows.length+'）'" name="follows">
     <el-alert v-if="nextFollow?.next_contact_at" :title="'下次联系：'+dateTime(nextFollow.next_contact_at)" :type="nextFollow.next_contact_at < data.today?'warning':'info'" :closable="false"/>
     <el-empty v-if="!data.follows.length" description="暂无跟进记录"/>
     <el-timeline class="follow-timeline"><el-timeline-item v-for="f in data.follows" :key="f.id" :timestamp="dateTime(f.follow_time || f.created_at)" placement="top"><div class="follow-card"><strong>{{f.owner_name || '未记录人员'}}</strong><el-tag size="small">{{f.method || '跟进'}}</el-tag><el-tag v-if="f.lead_id" size="small" type="info">线索阶段</el-tag><span v-if="f.lead_id" class="business-secondary"> 来源：{{f.origin_lead_name || ('线索 #'+f.lead_id)}}</span><p>{{f.content}}</p><p>对接人：{{f.contact_person || '未记录'}} · 跟进结果：{{f.result || '未记录'}}</p><span v-if="f.next_contact_at" class="business-secondary">计划下次联系：{{dateTime(f.next_contact_at)}}</span></div></el-timeline-item></el-timeline>
    </el-tab-pane>
    <el-tab-pane :label="'联系人（'+data.contacts.length+'）'" name="contacts"><el-table :data="data.contacts"><el-table-column prop="name" label="姓名"/><el-table-column prop="position" label="职务"/><el-table-column prop="phone" label="电话"/><el-table-column prop="email" label="邮箱"/><el-table-column label="主要联系人"><template #default="{row}"><el-tag v-if="row.is_main" type="success">主要联系人</el-tag></template></el-table-column></el-table></el-tab-pane>
    <el-tab-pane :label="'复购计划（'+data.plans.length+'）'" name="plans">
     <div class="toolbar"><el-button v-if="data.canWrite" type="primary" @click="editPlan()">新增复购计划</el-button></div><el-alert title="到期日期取首次提醒日期、最近已确认采购日期＋采购周期、延期日期中的最晚日期。订单取消后按剩余有效采购重新计算。" type="info" :closable="false"/>
     <el-table :data="data.plans"><el-table-column prop="product_name" label="产品" min-width="200"/><el-table-column label="采购周期" width="100"><template #default="{row}">{{row.cycle_days}}天</template></el-table-column><el-table-column prop="last_purchase" label="最近采购" width="130" :formatter="dateCell"/><el-table-column prop="due_date" label="下次提醒" width="130" :formatter="dateCell"/><el-table-column label="状态" width="110"><template #default="{row}"><el-tag :type="!row.enabled?'info':row.due_date<data.today?'danger':row.due_date===data.today?'warning':'success'">{{!row.enabled?'已停用':row.due_date<data.today?'已到期':row.due_date===data.today?'今日提醒':'未到期'}}</el-tag></template></el-table-column><el-table-column prop="remark" label="备注"/><el-table-column v-if="data.canWrite" label="操作" width="180"><template #default="{row}"><el-button link type="primary" @click="editPlan(row)">编辑</el-button><el-button link type="warning" @click="openSnooze(row)">延期</el-button><el-button link type="danger" @click="removePlan(row)">删除</el-button></template></el-table-column></el-table>
    </el-tab-pane>
   </el-tabs></el-card>
  </template>
  <FollowRecordDialog v-model="followVisible" :target="{kind:'customer',id:data?.customer.id,name:data?.customer.name,contactPerson:data?.customer.contact}" @saved="()=>{tab='follows';load()}" />
  <el-dialog v-model="planVisible" :title="plan.id?'编辑复购计划':'新增复购计划'" width="600px"><el-form label-width="110px"><el-form-item label="产品" required><el-select v-model="plan.productId" filterable style="width:100%"><el-option v-for="p in data?.products || []" :key="p.id" :value="p.id" :label="p.name"/></el-select></el-form-item><el-form-item label="采购周期" required><el-input-number v-model="plan.cycleDays" :min="1" :max="730"/><span>天</span></el-form-item><el-form-item label="首次提醒日期" required><el-date-picker v-model="plan.firstDueDate" type="date" value-format="YYYY-MM-DD" format="YYYY-MM-DD"/></el-form-item><el-form-item label="启用"><el-switch v-model="plan.enabled"/></el-form-item><el-form-item label="备注"><el-input v-model="plan.remark" type="textarea" maxlength="500"/></el-form-item></el-form><template #footer><el-button @click="planVisible=false">取消</el-button><el-button type="primary" :loading="saving" @click="savePlan">保存计划</el-button></template></el-dialog>
  <el-dialog v-model="snoozeVisible" title="延期复购提醒" width="500px"><el-form label-width="90px"><el-form-item label="延期至" required><el-date-picker v-model="snooze.date" type="date" value-format="YYYY-MM-DD" format="YYYY-MM-DD"/></el-form-item><el-form-item label="原因" required><el-input v-model="snooze.reason" type="textarea" maxlength="500"/></el-form-item></el-form><template #footer><el-button @click="snoozeVisible=false">取消</el-button><el-button type="primary" :loading="saving" @click="saveSnooze">保存延期</el-button></template></el-dialog>
 </div>
</template>
<script setup>
import {formatDateTime,formatDate,dateCell} from '@/utils/date-time'
import CustomerPrices from '@/components/CustomerPrices.vue'
import FollowRecordDialog from '@/components/FollowRecordDialog.vue'
import {ref,reactive,computed,onMounted,watch} from 'vue'
import {useRoute,useRouter} from 'vue-router'
import {ElMessage,ElMessageBox} from 'element-plus'
import request from '@/utils/request'
import BusinessHeader from '@/components/BusinessHeader.vue'
import CustomerCredit from './CustomerCredit.vue'
const route=useRoute(),router=useRouter(),data=ref(null),loading=ref(false),saving=ref(false),tab=ref('profile'),followVisible=ref(false),planVisible=ref(false),snoozeVisible=ref(false)
const follow=reactive({method:'电话沟通',content:'',nextContactAt:null}),plan=reactive({}),snooze=reactive({})
const nextFollow=computed(()=>data.value?.follows.find(f=>f.method!=='提醒调整'))
const profileFields={name:'客户名称',level:'客户等级',industry:'行业',current_owner:'当前负责人',contact:'主要联系人',phone:'联系电话',created_at:'建档时间',remark:'客户备注'}
const money=v=>Number(v||0).toFixed(2),date=formatDate,dateTime=formatDateTime
const base=()=>'/customers/'+route.params.id
async function load(){loading.value=true;try{data.value=(await request.get(base()+'/workspace')).data}finally{loading.value=false}}
async function saveFollow(){saving.value=true;try{await request.post(base()+'/activities',follow);followVisible.value=false;Object.assign(follow,{method:'电话沟通',content:'',nextContactAt:null});tab.value='follows';ElMessage.success('跟进已保存');await load()}finally{saving.value=false}}
function editPlan(row,productId){const existing=row || data.value.plans.find(p=>p.product_id===productId);Object.assign(plan,existing?{id:existing.id,productId:existing.product_id,cycleDays:existing.cycle_days,firstDueDate:existing.first_due_date,enabled:!!existing.enabled,remark:existing.remark}:{id:null,productId:productId||null,cycleDays:30,firstDueDate:data.value.today,enabled:true,remark:''});planVisible.value=true}
async function savePlan(){saving.value=true;try{await request[plan.id?'put':'post'](base()+'/repurchase-plans'+(plan.id?'/'+plan.id:''),plan);planVisible.value=false;tab.value='plans';ElMessage.success('复购计划已保存');await load()}finally{saving.value=false}}
async function removePlan(row){try{await ElMessageBox.confirm('删除“'+row.product_name+'”的复购计划？','确认删除')}catch{return}await request.delete(base()+'/repurchase-plans/'+row.id);ElMessage.success('计划已删除');load()}
function openSnooze(row){Object.assign(snooze,{id:row.id,date:null,reason:''});snoozeVisible.value=true}
async function saveSnooze(){saving.value=true;try{await request.post(base()+'/repurchase-plans/'+snooze.id+'/snooze',snooze);snoozeVisible.value=false;ElMessage.success('提醒已延期并记录原因');load()}finally{saving.value=false}}
onMounted(()=>{tab.value=String(route.query.tab||'profile');load()})
watch(()=>route.query.tab,v=>{tab.value=['profile','orders','follows','contacts','plans','credit','prices'].includes(String(v))?String(v):'profile'})
watch(()=>route.params.id,()=>{data.value=null;tab.value=String(route.query.tab||'profile');load()})
</script>
<style scoped>
.date-value{font-size:21px}.workspace-note{margin-top:20px;color:#8b97a8;font-size:13px}.follow-timeline{margin-top:25px;padding:0 20px}.follow-card{background:#f8fafc;border:1px solid #e7edf4;padding:18px;border-radius:8px}.follow-card strong{margin-right:12px}.follow-card p{white-space:pre-wrap;line-height:1.8;margin:14px 0;color:#526078}
</style>
