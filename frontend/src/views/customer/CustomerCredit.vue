<template>
 <div v-loading="loading">
  <el-alert v-if="error" :title="error" type="error" :closable="false"/>
  <template v-if="data">
   <el-alert :title="data.note" type="info" :closable="false" show-icon/>
   <el-descriptions :column="compact?2:3" border style="margin:15px 0">
    <el-descriptions-item label="授信管理">{{s.configured?'已启用':'未配置 / 未启用'}}</el-descriptions-item>
    <el-descriptions-item label="付款约定">{{!s.configured?'沿用原流程':s.payment_mode==='PREPAID'?'先款后货':(s.payment_anchor==='RECEIPT'?'全部签收':'订单确认')+'后'+s.payment_days+'天'}}</el-descriptions-item>
    <el-descriptions-item label="客户当前欠款">¥{{money(s.exposure)}}</el-descriptions-item><el-descriptions-item label="逾期欠款"><span :style="{color:Number(s.overdue)>0?'#f56c6c':''}">¥{{money(s.overdue)}}</span></el-descriptions-item>
    <el-descriptions-item label="信用额度">{{s.configured&&s.payment_mode==='CREDIT'?'¥'+money(s.credit_limit):'—'}}</el-descriptions-item><el-descriptions-item label="剩余额度">{{s.configured&&s.payment_mode==='CREDIT'?'¥'+money(s.available):'—'}}</el-descriptions-item>
   </el-descriptions>
   <template v-if="!compact"><el-button v-if="s.canManage" type="primary" @click="edit">设置授信与账期</el-button><p class="muted">配置仅用于后续订单确认；历史订单按原约定执行。VIP不自动获得赊销额度。</p>
    <h3>配置变更记录</h3><el-table :data="data.events" stripe><el-table-column prop="created_at" label="时间" width="190" :formatter="dateTimeCell"/><el-table-column prop="operator_name" label="操作人" width="100"/><el-table-column prop="reason" label="原因" min-width="180"/><el-table-column label="变更内容" min-width="230"><template #default="{row}"><el-popover trigger="click" width="600"><pre style="white-space:pre-wrap">修改前：{{pretty(row.before_json)}}
修改后：{{pretty(row.after_json)}}</pre><template #reference><el-button link type="primary">查看前后设置</el-button></template></el-popover></template></el-table-column></el-table>
   </template>
  </template>
  <el-dialog v-model="visible" title="设置客户授信与付款账期" width="650px" append-to-body :close-on-click-modal="false"><el-alert title="不会改写已确认订单的付款约定；配置变化后，尚未使用的授信例外授权需重新评估。" type="warning" :closable="false"/><el-form label-width="125px" style="margin-top:20px"><el-form-item label="启用管理"><el-switch v-model="form.enabled"/></el-form-item><el-form-item label="付款方式"><el-radio-group v-model="form.mode"><el-radio value="PREPAID">先款后货</el-radio><el-radio value="CREDIT">赊销账期</el-radio></el-radio-group></el-form-item><template v-if="form.mode==='CREDIT'"><el-form-item label="信用额度"><el-input-number v-model="form.limit" :min="0" :max="999999999999.99" :precision="2"/></el-form-item><el-form-item label="账期起算"><el-select v-model="form.anchor"><el-option value="CONFIRM" label="确认订单后"/><el-option value="RECEIPT" label="全部签收后"/></el-select></el-form-item><el-form-item label="付款天数"><el-input-number v-model="form.days" :min="1" :max="365" :precision="0"/> 天</el-form-item></template><el-form-item label="变更原因" required><el-input v-model="form.reason" type="textarea" maxlength="450" show-word-limit/></el-form-item></el-form><template #footer><el-button @click="visible=false">取消</el-button><el-button type="primary" :loading="saving" @click="save">保存并记录</el-button></template></el-dialog>
 </div>
</template>
<script setup>
import {dateTimeCell} from '@/utils/date-time'
import {ref,reactive,computed,watch} from 'vue'
import {ElMessage} from 'element-plus'
import request from '@/utils/request'
const props=defineProps({customerId:[Number,String],compact:Boolean}),emit=defineEmits(['changed'])
const data=ref(null),loading=ref(false),error=ref(''),visible=ref(false),saving=ref(false),form=reactive({})
let generation=0
const s=computed(()=>data.value?.summary||{}),money=v=>Number(v||0).toFixed(2)
const pretty=v=>{try{return JSON.stringify(typeof v==='string'?JSON.parse(v):v,null,2)}catch{return String(v)}}
async function load(){const version=++generation;data.value=null;if(!props.customerId)return;loading.value=true;try{const result=await request.get('/credit/customers/'+props.customerId);if(version===generation){data.value=result.data;error.value=''}}catch(e){if(version===generation)error.value=e.message||'授信读取失败'}finally{if(version===generation)loading.value=false}}
function edit(){Object.assign(form,{revision:s.value.credit_revision,enabled:!!s.value.configured,limit:Number(s.value.credit_limit),mode:s.value.payment_mode,anchor:s.value.payment_anchor,days:Math.max(1,s.value.payment_days),reason:''});visible.value=true}
async function save(){if(!form.reason?.trim()){ElMessage.warning('请填写变更原因');return}saving.value=true;try{await request.put('/credit/customers/'+props.customerId,{...form,...(form.mode==='PREPAID'?{days:0,anchor:'CONFIRM',limit:0}:{})});visible.value=false;await load();emit('changed');ElMessage.success('授信与账期已保存，历史订单约定保持原样')}finally{saving.value=false}}
watch(()=>props.customerId,()=>{visible.value=false;load()},{immediate:true})
</script>
<style scoped>.muted{color:#909399;font-size:13px;margin:15px 0}</style>
