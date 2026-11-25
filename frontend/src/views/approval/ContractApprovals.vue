<template>
 <div>
  <el-alert title="合同审批按提交时的规则与合同内容逐级处理，申请人不能自审。通过后需登记签署并设为执行中；重要信息或附件变化后须重新审批。合同审批暂不使用订单审批的代办安排。" type="info" :closable="false"/>
  <div class="contract-review-tools"><el-radio-group v-if="!contractId" v-model="tab" @change="load"><el-radio-button value="todo">待我审批</el-radio-button><el-radio-button value="mine">我发起的</el-radio-button><el-radio-button value="done">我已处理</el-radio-button><el-radio-button value="all">管理范围</el-radio-button></el-radio-group><el-button @click="load">刷新</el-button></div>
  <el-alert v-if="error" :title="error" type="error" :closable="false"/>
  <el-table :data="rows" stripe v-loading="loading" empty-text="当前范围暂无合同审批"><el-table-column prop="contract_no" label="合同编号" min-width="170"/><el-table-column prop="customer_name" label="客户" min-width="180"/><el-table-column prop="applicant" label="申请人" width="100"/><el-table-column prop="current_step" label="当前节点" width="100"/><el-table-column prop="status" label="状态" width="110"/><el-table-column label="提交时间" min-width="180"><template #default="{row}">{{formatTime(row.created_at)}}</template></el-table-column><el-table-column label="最近更新时间" min-width="180"><template #default="{row}">{{formatTime(row.updated_at)}}</template></el-table-column><el-table-column prop="reason" label="申请说明" min-width="180"/><el-table-column label="操作" width="220"><template #default="{row}"><el-button link type="primary" @click="detail=row">详情</el-button><el-button v-if="row.canReview" link type="success" @click="review(row,true)">通过</el-button><el-button v-if="row.canReview" link type="danger" @click="review(row,false)">驳回</el-button><el-button v-if="row.canWithdraw" link type="warning" @click="withdraw(row)">撤回</el-button></template></el-table-column></el-table>
  <el-dialog :model-value="!!detail" title="合同审批详情" width="900px" append-to-body @close="detail=null"><template v-if="detail"><p>{{detail.contract_no}} · {{detail.status}} · 第 {{detail.current_step}} 级</p><el-button link type="primary" @click="router.push({path:'/order/contract',query:{contractId:detail.contract_id}})">查看原合同</el-button><p class="approval-times">提交时间：{{formatTime(detail.created_at)}}　最近更新时间：{{formatTime(detail.updated_at)}}</p><h3>提交时合同内容</h3><el-descriptions border :column="2"><el-descriptions-item label="客户">{{snapshot.customer_name}}</el-descriptions-item><el-descriptions-item label="金额">¥{{Number(snapshot.amount||0).toFixed(2)}}</el-descriptions-item><el-descriptions-item label="签署日期">{{formatDate(snapshot.sign_date)}}</el-descriptions-item><el-descriptions-item label="提交原因">{{detail.reason}}</el-descriptions-item></el-descriptions><h3>审批节点与意见</h3><el-table :data="detail.steps"><el-table-column label="角色"><template #default="{row}">{{roles[row.role]||row.role}}</template></el-table-column><el-table-column prop="approverName" label="指定审批人"/><el-table-column prop="status" label="结果"/><el-table-column prop="opinion" label="意见" min-width="210"/><el-table-column label="处理时间" min-width="190"><template #default="{row}">{{formatTime(row.reviewedAt)}}</template></el-table-column></el-table></template></el-dialog>
 </div>
</template>
<script setup>
import {formatDateTime,formatDate} from '@/utils/date-time'
import {ref,computed,onMounted,watch} from 'vue'
import {useRouter} from 'vue-router'
import {ElMessage,ElMessageBox} from 'element-plus'
import request from '@/utils/request'
const props=defineProps({contractId:[Number,String]})
const router=useRouter(),rows=ref([]),loading=ref(false),error=ref(''),tab=ref('todo'),detail=ref(null),busy=ref(false)
const formatTime=formatDateTime
const roles={OWNER:'企业负责人',MANAGER:'销售经理',DIRECTOR:'销售总监',ADMIN:'系统管理员',FINANCE:'财务'}
const snapshot=computed(()=>{try{return typeof detail.value?.snapshot==='string'?JSON.parse(detail.value.snapshot):detail.value?.snapshot||{}}catch{return {}}})
let sequence=0
async function load(){const seq=++sequence;loading.value=true;error.value='';try{const r=await request.get(props.contractId?`/contracts/${props.contractId}/approvals`:'/contract-approvals',{params:props.contractId?{}:{tab:tab.value}});if(seq===sequence)rows.value=r.data}catch{if(seq===sequence)error.value='合同审批加载失败，请检查权限后重试'}finally{if(seq===sequence)loading.value=false}}
async function review(row,pass){if(busy.value)return;let reason;try{({value:reason}=await ElMessageBox.prompt('请核对提交时的合同内容，填写审批意见。',pass?'通过合同审批':'驳回合同审批',{inputType:'textarea',inputValidator:v=>!!v?.trim()&&v.length<=500||'请填写500字以内意见'}))}catch{return}busy.value=true;try{const r=await request.post(`/contract-approvals/${row.id}/review`,{pass,reason,expectedStep:row.current_step});if(detail.value?.id===row.id)detail.value=r.data;ElMessage.success(r.data.status==='已失效'?'合同内容已变化，请重新提交':'审批已处理');await load()}finally{busy.value=false}}
async function withdraw(row){if(busy.value)return;try{await ElMessageBox.confirm('撤回后需要重新提交合同审批，是否继续？','撤回申请')}catch{return}busy.value=true;try{await request.post(`/contract-approvals/${row.id}/withdraw`);await load();detail.value=null}finally{busy.value=false}}
watch(()=>props.contractId,load)
onMounted(load)
</script>
<style scoped>.contract-review-tools{display:flex;gap:14px;align-items:center;margin:18px 0;flex-wrap:wrap}</style>
