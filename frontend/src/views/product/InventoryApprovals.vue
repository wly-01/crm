<template>
 <div>
  <el-alert title="盘点、报损和手工调整由商品管理员申请，销售总监审核；管理员可处理异常，但不能自审。通过后一次性更新库存。申请后的库存流水有变化时，原申请失效，需重新盘点提交。此流程为独立单级审批。" type="info" :closable="false" show-icon/>
  <div class="filters"><el-input v-model="keyword" clearable placeholder="产品名称 / 申请人"/><el-select v-model="status" clearable placeholder="全部状态"><el-option v-for="s in ['待审批','已执行','已驳回','已撤回','已失效']" :key="s" :label="s" :value="s"/></el-select><el-checkbox v-model="onlyMine">待我审批</el-checkbox><el-button @click="load">刷新</el-button></div>
  <el-alert v-if="error" :title="error" type="error" :closable="false"/>
  <el-table :data="filtered" v-loading="loading" stripe>
   <el-table-column prop="id" label="申请ID" width="85"/><el-table-column prop="product_name" label="产品" min-width="180"/><el-table-column prop="action" label="类型" width="80"/><el-table-column label="账面 → 申请库存" width="150"><template #default="{row}">{{row.stock_before??'未登记'}} → {{row.stock_after}}</template></el-table-column><el-table-column label="差异" width="90"><template #default="{row}">{{row.stock_before==null?'首次登记':row.stock_after-row.stock_before}}</template></el-table-column><el-table-column prop="applicant_name" label="申请人" width="110"/><el-table-column prop="approver_name" label="指定审批人" width="110"/><el-table-column prop="status" label="状态" width="100"/><el-table-column label="操作" width="140" fixed="right"><template #default="{row}"><el-button link type="primary" @click="view(row.id)">{{row.canReview?'审核':'详情'}}</el-button><el-button v-if="row.canWithdraw" link type="warning" @click="withdraw(row.id)">撤回</el-button></template></el-table-column>
  </el-table>
  <el-dialog v-model="visible" title="库存调整申请详情" width="800px" append-to-body :close-on-click-modal="false">
   <template v-if="detail"><el-descriptions :column="2" border><el-descriptions-item label="申请编号">#{{detail.id}}</el-descriptions-item><el-descriptions-item label="产品">{{detail.product_name}}</el-descriptions-item><el-descriptions-item label="类型 / 状态">{{detail.action}} / {{detail.status}}</el-descriptions-item><el-descriptions-item label="账面 → 申请库存">{{detail.stock_before??'未登记'}} → {{detail.stock_after}}</el-descriptions-item><el-descriptions-item label="提交时订单占用">{{detail.reserved_before}}</el-descriptions-item><el-descriptions-item label="申请人">{{detail.applicant_name}}</el-descriptions-item><el-descriptions-item label="指定审批人">{{detail.approver_name}}</el-descriptions-item><el-descriptions-item label="实际处理人">{{detail.reviewer_name||'—'}}</el-descriptions-item><el-descriptions-item label="申请原因" :span="2">{{detail.reason}}</el-descriptions-item><el-descriptions-item label="审核意见" :span="2">{{detail.opinion||'—'}}</el-descriptions-item></el-descriptions>
    <h3>处理记录</h3><el-timeline><el-timeline-item v-for="event in detail.events" :key="event.id" :timestamp="formatDateTime(event.created_at)">{{event.action}} · {{event.operator_name}}<p>{{event.reason}}</p></el-timeline-item></el-timeline>
    <el-input v-if="detail.canReview" v-model="opinion" type="textarea" maxlength="450" show-word-limit placeholder="请填写审核依据或驳回原因"/>
   </template><template #footer><el-button @click="visible=false">关闭</el-button><template v-if="detail?.canReview"><el-button type="danger" :loading="busy" @click="decide(false)">驳回</el-button><el-button type="primary" :loading="busy" @click="decide(true)">批准并更新库存</el-button></template></template>
  </el-dialog>
 </div>
</template>
<script setup>
import {formatDateTime} from '@/utils/date-time'
import {ref,computed,onMounted,watch} from 'vue'
import {ElMessage,ElMessageBox} from 'element-plus'
import request from '@/utils/request'
const props=defineProps({initialId:String}),emit=defineEmits(['changed'])
const rows=ref([]),loading=ref(false),error=ref(''),keyword=ref(''),status=ref(''),onlyMine=ref(false),visible=ref(false),detail=ref(null),opinion=ref(''),busy=ref(false)
const filtered=computed(()=>rows.value.filter(r=>(!status.value||r.status===status.value)&&(!onlyMine.value||r.canReview)&&(!keyword.value||[r.product_name,r.applicant_name].some(s=>String(s||'').includes(keyword.value)))))
async function load(){loading.value=true;try{rows.value=(await request.get('/inventory-adjustments')).data;error.value=''}catch(e){error.value=e.message||'申请加载失败'}finally{loading.value=false}}
async function view(id){detail.value=(await request.get('/inventory-adjustments/'+id)).data;opinion.value='';visible.value=true}
async function decide(pass){if(!opinion.value.trim()){ElMessage.warning('请填写审核意见');return}try{await ElMessageBox.confirm(pass?'通过后立即更新库存；库存已变化的申请将失效。确认继续？':'确认驳回此申请？','审核确认')}catch{return}busy.value=true;try{const result=await request.post('/inventory-adjustments/'+detail.value.id+'/review',{pass,reason:opinion.value});detail.value=result.data;ElMessage[detail.value.status==='已失效'?'warning':'success'](detail.value.status==='已失效'?'库存已变化，申请失效，请重新盘点提交':'审核结果已保存');await load();emit('changed')}finally{busy.value=false}}
async function withdraw(id){let value;try{({value}=await ElMessageBox.prompt('请输入撤回原因','撤回申请',{inputValidator:v=>!!v?.trim()&&v.length<=450||'请填写450字以内原因'}))}catch{return}await request.post('/inventory-adjustments/'+id+'/withdraw',{reason:value});await load();emit('changed')}
watch(()=>props.initialId,id=>{if(id)view(id)})
onMounted(async()=>{await load();if(props.initialId)await view(props.initialId)})
</script>
<style scoped>.filters{display:flex;align-items:center;gap:12px;margin:18px 0}.filters .el-input{max-width:280px}.filters .el-select{width:160px}</style>
