<template>
 <span class="difference-actions"><el-button v-if="info.canRequest" link type="warning" :disabled="busy" @click="open">申请差异结案</el-button><el-tag v-if="info.status==='差异待审批'" type="warning">差异结案审批中</el-tag><el-button v-if="info.approval?.canView" link type="primary" @click="router.push({path:'/approval',query:{approvalId:info.approval.id}})">查看差异审批</el-button><el-button v-if="info.canWithdraw" link :disabled="busy" @click="withdraw">撤回差异申请</el-button><el-tag v-if="info.closed" type="success">差异核定 ¥{{money(info.amount)}}</el-tag><el-button v-if="error" link type="danger" @click="load">差异状态加载失败，重试</el-button></span>
 <el-dialog v-model="visible" title="申请退货差异结案" width="min(980px,95vw)" append-to-body :close-on-click-modal="false">
  <el-alert title="请先保存累计实收及合格数量。差异审批通过后，仅合格品入库，按实收数量核定退货金额；未收到的商品不退款。此处不会直接退款，实际结算仍须退款授权。" type="warning" :closable="false"/>
  <template v-if="info.preview"><p>原申请金额：¥{{money(info.preview.originalAmount)}}　按实收核定：<strong>¥{{money(info.preview.amount)}}</strong></p><el-table :data="info.preview.items"><el-table-column prop="productName" label="商品" min-width="150"/><el-table-column prop="quantity" label="申请退货"/><el-table-column prop="received" label="实收"/><el-table-column prop="good" label="合格"/><el-table-column prop="bad" label="不合格"/><el-table-column prop="missing" label="未收到"/><el-table-column label="核定金额" min-width="110"><template #default="{row}">¥{{money(row.amount)}}</template></el-table-column></el-table><el-alert v-if="info.preview.receivedCount===0" title="本次实收为零：审批通过后直接结束退货，不入库、不生成退款。" :closable="false" type="info"/></template>
  <el-input v-model="reason" type="textarea" :rows="3" maxlength="500" show-word-limit placeholder="填写短收原因、与客户确认的结果及不再等待剩余商品的依据" style="margin-top:18px"/>
  <template #footer><el-button @click="visible=false">取消</el-button><el-button type="primary" :loading="busy" :disabled="!info.canRequest" @click="submit">提交差异结案审批</el-button></template>
 </el-dialog>
</template>
<script setup>
import {ref,watch} from 'vue'
import {useRouter} from 'vue-router'
import {ElMessage,ElMessageBox} from 'element-plus'
import request from '@/utils/request'
const props=defineProps({baseUrl:{type:String,required:true}}),emit=defineEmits(['changed']),info=ref({}),visible=ref(false),busy=ref(false),reason=ref(''),error=ref(false)
const router=useRouter()
const money=v=>Number(v||0).toFixed(2)
let generation=0
async function load(){const seq=++generation;try{const r=await request.get(props.baseUrl+'/difference');if(seq!==generation)return;info.value=r.data;error.value=false}catch{if(seq===generation)error.value=true}}
async function open(){await load();if(!info.value.canRequest){ElMessage.warning('验收状态已变化，请刷新后重试');return}reason.value='';visible.value=true}
async function submit(){if(!reason.value.trim()){ElMessage.warning('请填写差异结案原因');return}busy.value=true;try{await request.post(props.baseUrl+'/difference',{reason:reason.value,expectedAmount:info.value.preview.amount,expectedRevision:info.value.preview.revision});visible.value=false;ElMessage.success('已提交差异结案审批，审批前不入库、不退款');await load();emit('changed')}catch{}finally{busy.value=false}}
async function withdraw(){let why;try{why=(await ElMessageBox.prompt('请填写撤回原因','撤回差异结案',{inputType:'textarea',inputValidator:v=>!!v?.trim()&&v.length<=500||'请填写500字以内的原因'})).value}catch{return}busy.value=true;try{await request.post(props.baseUrl+'/difference-withdraw',{reason:why});await load();emit('changed')}catch{}finally{busy.value=false}}
watch(()=>props.baseUrl,()=>{visible.value=false;load()},{immediate:true})
</script>
<style scoped>.difference-actions{display:inline-flex;gap:8px;align-items:center;flex-wrap:wrap}.el-alert{margin:14px 0}</style>
