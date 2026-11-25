<template>
 <div>
  <p>履约状态：<el-tag>{{order.fulfillment_status}}</el-tag></p>
  <el-table :data="order.reservations" stripe><el-table-column prop="product_name" label="商品" min-width="240"/><el-table-column prop="unit" label="单位"/><el-table-column prop="quantity" label="订购数量"/><el-table-column prop="shipped_quantity" label="已发货"/><el-table-column label="待发货"><template #default="{row}">{{row.quantity-row.shipped_quantity}}</template></el-table-column></el-table>
  <el-button v-if="canShip && order.status==='已确认' && remaining.length" type="primary" style="margin-top:16px" @click="open">登记发货</el-button>
  <el-divider>物流与签收记录</el-divider>
  <el-empty v-if="!order.shipments?.length" description="尚无发货记录" :image-size="50"/>
  <el-card v-for="s in order.shipments" :key="s.id" shadow="never" style="margin:12px 0"><div class="shipment-heading"><strong>{{s.carrier}} · {{s.tracking_no}}</strong><el-button link type="primary" @click="attachmentId=s.id;attachmentsVisible=true">发货与签收凭证</el-button><el-tag :type="s.status==='已签收'?'success':'primary'">{{s.status}}</el-tag><el-button v-if="canShip && s.status==='已发货'" link type="success" :disabled="busy" @click="receive(s)">登记签收</el-button></div><p class="note">发货：{{time(s.shipped_at)}} · {{s.operator_name}} <span v-if="s.received_at">　签收登记：{{time(s.received_at)}} · {{s.received_by}}</span></p><p v-for="i in s.items" :key="i.product_id">{{i.product_name}} × {{i.quantity}} {{i.unit}}</p><p v-if="s.remark" class="note">{{s.remark}}</p></el-card>
  <el-dialog v-model="visible" title="登记本次发货" width="760px" append-to-body><el-alert title="请按实际发货填写；保存后扣减实物库存并释放对应占用，不能重复发货。" type="info" :closable="false"/><el-form label-width="100px" style="margin-top:20px"><el-form-item label="物流公司" required><el-input v-model="form.carrier" maxlength="100"/></el-form-item><el-form-item label="运单号" required><el-input v-model="form.trackingNo" maxlength="100"/></el-form-item><el-form-item label="备注"><el-input v-model="form.remark" maxlength="500"/></el-form-item></el-form><el-table :data="form.items"><el-table-column prop="name" label="商品" min-width="240"/><el-table-column prop="remaining" label="待发数量" width="100"/><el-table-column label="本次发货" width="190"><template #default="{row}"><el-input-number v-model="row.quantity" :min="0" :max="row.remaining" :precision="0"/></template></el-table-column></el-table><template #footer><el-button @click="visible=false">取消</el-button><el-button type="primary" :loading="busy" @click="ship">确认发货并出库</el-button></template></el-dialog>
 <el-drawer v-model="attachmentsVisible" title="发货与签收凭证附件" size="95%" append-to-body destroy-on-close><BusinessAttachments v-if="attachmentsVisible" target-type="SHIPMENT" :target-id="attachmentId"/></el-drawer>
 </div>
</template>
<script setup>
import {formatDateTime} from '@/utils/date-time'
import {ref,reactive,computed} from 'vue'
import {ElMessage,ElMessageBox} from 'element-plus'
import request from '@/utils/request'
import BusinessAttachments from '@/components/BusinessAttachments.vue'
const attachmentsVisible=ref(false),attachmentId=ref()
const props=defineProps({order:{type:Object,required:true},canShip:Boolean}),emit=defineEmits(['changed'])
const visible=ref(false),busy=ref(false),form=reactive({items:[]})
const remaining=computed(()=>(props.order.reservations||[]).filter(r=>r.quantity>r.shipped_quantity))
const time=formatDateTime
function open(){Object.assign(form,{requestKey:crypto.randomUUID(),carrier:'',trackingNo:'',remark:'',items:remaining.value.map(r=>({productId:r.product_id,name:r.product_name,remaining:r.quantity-r.shipped_quantity,quantity:r.quantity-r.shipped_quantity}))});visible.value=true}
async function ship(){if(!form.carrier.trim() || !form.trackingNo.trim() || !form.items.some(i=>i.quantity>0)){ElMessage.warning('请填写物流信息并选择发货数量');return}busy.value=true;try{await request.post('/sales-orders/'+props.order.id+'/shipments',{...form,items:form.items.filter(i=>i.quantity>0).map(i=>({productId:i.productId,quantity:i.quantity}))});visible.value=false;ElMessage.success('发货已记录，库存已出库');emit('changed')}finally{busy.value=false}}
async function receive(s){try{await ElMessageBox.confirm('确认本批次已实际签收？系统会记录登记时间和操作人。','登记签收')}catch{return}busy.value=true;try{await request.post('/sales-orders/'+props.order.id+'/shipments/'+s.id+'/receive');ElMessage.success('签收已记录');emit('changed')}finally{busy.value=false}}
</script>
<style scoped>.shipment-heading{display:flex;gap:16px;align-items:center}.note{color:#909399;font-size:13px}</style>
