<template>
 <div class="business-page">
  <BusinessHeader title="库存管理" description="确认订单占用，实际发货才出库；盘点、报损和手工调整提交审批，通过后更新库存。"><el-button v-if="canUseApprovals" @click="approvalsVisible=true">盘点与调整申请</el-button><el-button @click="load">刷新</el-button></BusinessHeader>
  <div class="business-stat-grid"><div class="business-stat"><div class="business-stat-label">库存预警</div><div class="business-stat-value">{{low.length}} 项</div><div class="business-stat-note">可用库存不高于预警线</div></div><div class="business-stat"><div class="business-stat-label">存在订单占用</div><div class="business-stat-value">{{products.filter(p=>p.reserved_stock>0).length}} 项</div><div class="business-stat-note">已确认、尚未发货</div></div><div class="business-stat"><div class="business-stat-label">未登记实物库存</div><div class="business-stat-value">{{products.filter(p=>p.stock==null).length}} 项</div><div class="business-stat-note">需先盘点登记才能接单</div></div></div>
  <el-alert v-if="low.length" :title="'有 '+low.length+' 项商品需要关注库存，可筛选预警商品查看。'" type="warning" show-icon :closable="false" style="margin-bottom:16px"/>
  <el-card shadow="never"><div class="toolbar"><el-input v-model="keyword" placeholder="搜索产品名称 / 编码" clearable style="width:320px" @input="page=1"/><el-checkbox v-model="onlyLow" @change="page=1">只看库存预警</el-checkbox></div>
   <el-table :data="filtered.slice((page-1)*10,page*10)" stripe>
    <el-table-column prop="name" label="产品" min-width="220"/><el-table-column prop="code" label="编码" min-width="160"/><el-table-column prop="unit" label="单位" width="70"/>
    <el-table-column label="实物库存" width="110"><template #default="{row}">{{row.stock??'未登记'}}</template></el-table-column><el-table-column prop="reserved_stock" label="订单占用" width="100"/><el-table-column label="可用库存" width="120"><template #default="{row}"><el-tag :type="isLow(row)?'danger':'success'">{{row.available_stock??'未登记'}}</el-tag></template></el-table-column><el-table-column prop="safety_stock" label="预警线" width="90"/><el-table-column prop="status" label="状态" width="90"/>
    <el-table-column label="操作" width="400" fixed="right"><template #default="{row}"><el-button link type="primary" @click="history(row)">库存流水</el-button><template v-if="canStock"><el-button link type="primary" @click="edit(row,'入库')">入库</el-button><el-button link type="warning" @click="edit(row,'盘点')">盘点申请</el-button><el-button link type="danger" @click="edit(row,'报损')">报损</el-button><el-button link @click="edit(row,'调整')">调整</el-button><el-button link @click="edit(row,'预警设置')">预警设置</el-button></template></template></el-table-column>
   </el-table><el-pagination v-model:current-page="page" :total="filtered.length" :page-size="10" layout="total,prev,pager,next" background style="margin-top:20px;justify-content:flex-end"/>
  </el-card>
  <el-dialog v-model="visible" :title="form.action+' · '+form.name" width="560px"><el-alert :title="form.action==='入库'?'录入本次增加的实物数量。':['盘点','报损','调整'].includes(form.action)?'提交后等待销售总监审核；盘点填实物总量，报损填减少数量，调整填增减差额（减少填负数）。':'可用库存不高于预警线时提醒。'" :closable="false" type="info"/><el-form label-width="100px" style="margin-top:20px"><el-form-item v-if="form.action!=='预警设置'" :label="form.action==='入库'?'本次入库':form.action==='报损'?'报损数量':form.action==='调整'?'增减差额':'实物总量'"><el-input-number v-model="form.quantity" :min="form.action==='调整'?-100000000:['入库','报损'].includes(form.action)?1:0" :max="100000000" :precision="0"/></el-form-item><el-form-item v-else label="预警线"><el-input-number v-model="form.safetyStock" :min="0" :max="100000000" :precision="0"/></el-form-item><el-form-item label="原因" required><el-input v-model="form.reason" type="textarea" maxlength="500" show-word-limit/></el-form-item></el-form><template #footer><el-button @click="visible=false">取消</el-button><el-button type="primary" :loading="busy" @click="save">{{['盘点','报损','调整'].includes(form.action)?'提交审批':'确认并记录'}}</el-button></template></el-dialog>
  <el-dialog v-model="logsVisible" :title="logName+' · 库存流水'" width="1100px"><el-table :data="logs" stripe><el-table-column label="时间" width="180"><template #default="{row}">{{formatDateTime(row.created_at)}}</template></el-table-column><el-table-column prop="action" label="操作" width="110"/><el-table-column label="实物变化" width="130"><template #default="{row}">{{row.stock_before??'未登记'}} → {{row.stock_after??'未登记'}}</template></el-table-column><el-table-column label="占用变化" width="120"><template #default="{row}">{{row.reserved_before}} → {{row.reserved_after}}</template></el-table-column><el-table-column label="操作人" width="100"><template #default="{row}">{{row.operator_name||'系统迁移'}}</template></el-table-column><el-table-column prop="order_id" label="订单ID" width="90"/><el-table-column prop="adjustment_id" label="调整申请ID" width="110"/><el-table-column prop="reason" label="原因" min-width="240"/></el-table></el-dialog>
 <el-drawer v-model="approvalsVisible" title="库存盘点、报损与调整审批" size="95%" destroy-on-close><InventoryApprovals v-if="approvalsVisible" @changed="load"/></el-drawer>
 </div>
</template>
<script setup>
import {formatDateTime} from '@/utils/date-time'
import {ref,reactive,computed,onMounted} from 'vue'
import {ElMessage} from 'element-plus'
import request from '@/utils/request'
import BusinessHeader from '@/components/BusinessHeader.vue'
import InventoryApprovals from './InventoryApprovals.vue'
import {useUserStore} from '@/store/user'
const userStore=useUserStore(),approvalsVisible=ref(false)
const canUseApprovals=computed(()=>userStore.userInfo?.roleCodes?.some(r=>['ROLE_ADMIN','ROLE_SALES_DIRECTOR','ROLE_PRODUCT_ADMIN'].includes(r)))
const products=ref([]),canStock=ref(false),keyword=ref(''),onlyLow=ref(false),page=ref(1),visible=ref(false),busy=ref(false),logsVisible=ref(false),logs=ref([]),logName=ref(''),form=reactive({})
const isLow=p=>p.available_stock!=null && p.available_stock<=p.safety_stock
const low=computed(()=>products.value.filter(isLow))
const filtered=computed(()=>products.value.filter(p=>(!keyword.value || (p.name+(p.code||'')).includes(keyword.value)) && (!onlyLow.value || isLow(p))))
async function load(){const {data}=await request.get('/inventory');products.value=data.products;canStock.value=data.canStock}
function edit(row,action){Object.assign(form,{id:row.id,name:row.name,action,requestKey:crypto.randomUUID(),quantity:['入库','报损'].includes(action)?1:action==='调整'?0:row.stock??0,safetyStock:row.safety_stock,reason:''});visible.value=true}
async function save(){if(!form.reason?.trim()){ElMessage.warning('请填写操作原因');return}busy.value=true;try{const approval=['盘点','报损','调整'].includes(form.action);await request.post(approval?'/inventory-adjustments':'/inventory/'+form.id+'/change',approval?{...form,productId:form.id}:form);visible.value=false;ElMessage.success(approval?'申请已提交，审批通过后更新库存':'库存变化已记录');await load()}finally{busy.value=false}}
async function history(row){logs.value=(await request.get('/inventory/'+row.id+'/logs')).data;logName.value=row.name;logsVisible.value=true}
onMounted(load)
</script>
<style scoped>.toolbar{display:flex;gap:20px;align-items:center;margin-bottom:20px}</style>
