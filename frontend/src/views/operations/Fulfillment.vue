<template>
 <section class="operations" v-loading="loading">
  <div class="heading"><div><h1>仓储发货</h1><p>按订单分批发货、登记签收，并验收已批准的退货。</p></div><el-button @click="load">刷新</el-button></div>
  <el-alert v-if="error" :title="error" type="error" :closable="false"/>
  <el-tabs v-model="tab"><el-tab-pane label="订单发货" name="orders">
   <el-input v-model="keyword" placeholder="搜索订单编号 / 客户" clearable class="search"/>
   <el-table :data="filteredOrders" stripe><el-table-column prop="order_no" label="订单编号" min-width="190"/><el-table-column prop="customer_name" label="客户" min-width="220"/><el-table-column prop="fulfillment_status" label="交付状态" width="130"/><el-table-column prop="confirmed_at" label="确认时间" min-width="180" :formatter="dateTimeCell"/><el-table-column label="操作" width="140"><template #default="{row}"><el-button link type="primary" @click="open(row.id)">{{ orderAction(row) }}</el-button></template></el-table-column></el-table>
  </el-tab-pane><el-tab-pane label="退货验收" name="returns"><el-table :data="data.inspections||[]" stripe><el-table-column prop="return_no" label="退货单号" min-width="240"/><el-table-column prop="reason" label="退货原因" min-width="200"/><el-table-column prop="status" label="状态"/><el-table-column label="操作" min-width="280"><template #default="{row}"><el-button v-if="data.canShip&&row.status==='待收货'" link type="primary" @click="openInspection(row)">验收</el-button><ReturnDifference :key="`${row.id}-${row.status}-${row.inspection_revision}`" :base-url="`/fulfillment/orders/${row.order_id}/returns/${row.id}`" @changed="load"/></template></el-table-column></el-table></el-tab-pane><el-tab-pane label="库存概况" name="stock"><el-table :data="stockRows" stripe><el-table-column prop="name" label="商品" min-width="200"/><el-table-column prop="unit" label="单位"/><el-table-column prop="stock" label="实物库存"/><el-table-column prop="reserved_stock" label="已占用"/><el-table-column prop="available_stock" label="可用库存"/><el-table-column prop="safety_stock" label="预警线"/></el-table></el-tab-pane></el-tabs>
  <el-pagination v-model:current-page="page" v-model:page-size="pageSize" :total="total" :page-sizes="[15,30,50,100]" layout="total, sizes, prev, pager, next, jumper" style="margin-top:20px;justify-content:flex-end;flex-wrap:wrap"/>
  <el-dialog v-model="visible" title="订单交付" width="min(1000px, 95vw)" :close-on-click-modal="false">
   <p>{{detail.order_no}} · {{detail.customer_name}}</p><el-alert title="发货会同步扣减实物库存和订单占用库存；签收不再扣减库存。" type="info" :closable="false"/>
   <el-table :data="lines"><el-table-column prop="product_name" label="商品" min-width="180"/><el-table-column prop="quantity" label="订单数量"/><el-table-column prop="shipped_quantity" label="已发数量"/><el-table-column label="本次发货" width="190"><template #default="{row}"><el-input-number v-if="data.canShip && row.quantity > row.shipped_quantity" v-model="row.send" :min="0" :max="row.quantity-row.shipped_quantity" :precision="0"/><el-tag v-else-if="row.quantity <= row.shipped_quantity" type="success" effect="plain">已发完</el-tag><span v-else>—</span></template></el-table-column></el-table>
   <el-form v-if="data.canShip&&lines.some(l=>l.quantity>l.shipped_quantity)" label-width="90px" class="shipment-form"><el-form-item label="物流公司" required><el-input v-model="form.carrier" maxlength="100"/></el-form-item><el-form-item label="运单号" required><el-input v-model="form.trackingNo" maxlength="100"/></el-form-item><el-form-item label="备注"><el-input v-model="form.remark" maxlength="500"/></el-form-item><el-button type="primary" :loading="busy" @click="ship">确认本批发货</el-button></el-form>
   <h3>物流记录</h3><el-table :data="detail.shipments||[]"><el-table-column prop="carrier" label="物流公司"/><el-table-column prop="tracking_no" label="运单号" min-width="190"/><el-table-column prop="status" label="状态"/><el-table-column prop="shipped_at" label="发货时间" min-width="180" :formatter="dateTimeCell"/><el-table-column prop="received_at" label="签收时间" min-width="180" :formatter="dateTimeCell"/><el-table-column label="操作" width="100"><template #default="{row}"><el-button v-if="data.canShip&&row.status==='已发货'" link type="primary" :disabled="busy" @click="receive(row)">登记签收</el-button></template></el-table-column></el-table>
  </el-dialog>
  <el-dialog v-model="inspectionVisible" title="退货验收" width="min(1050px, 95vw)" :close-on-click-modal="false"><ReturnInspectionTable :items="inspection.items"/><el-input v-model="inspection.reason" type="textarea" maxlength="500" placeholder="填写验收说明；如有短收或不合格品，请说明数量差异及处理情况"/><template #footer><el-button :disabled="busy" @click="inspectionVisible=false;load()">关闭并刷新</el-button><el-button type="primary" :loading="busy" @click="inspect">{{ inspection.items.every(i=>i.receivedQuantity===i.quantity)?'确认收齐并入库':'暂存收货差异' }}</el-button></template></el-dialog>
 </section>
</template>
<script setup>
import {dateTimeCell} from '@/utils/date-time'
import {ref,reactive,computed,onMounted} from 'vue'
import {useRoute} from 'vue-router'
import {ElMessage,ElMessageBox} from 'element-plus'
import request from '@/utils/request'
import ReturnDifference from '@/components/ReturnDifference.vue'
import ReturnInspectionTable from '@/components/ReturnInspectionTable.vue'
import {useListPagination} from '@/utils/list-pagination'
import {requestKey} from '@/utils/request-key'
const stockRows=ref([])
const route=useRoute(),data=ref({}),loading=ref(false),busy=ref(false),error=ref(''),keyword=ref(''),tab=ref('orders'),visible=ref(false),detail=ref({}),lines=ref([]),inspectionVisible=ref(false)
const form=reactive({carrier:'',trackingNo:'',remark:'',requestKey:''}),inspection=reactive({items:[],reason:''})
const filteredOrders=computed(()=>data.value.orders||[])
const {page,pageSize,total}=useListPagination(load,[tab],keyword)
let loadSequence=0
function orderAction(row){if(row.fulfillment_status==='已签收')return '查看记录';if(row.fulfillment_status==='已发货')return '查看物流';if(!data.value.canShip)return '查看记录';return row.fulfillment_status==='部分发货'?'继续发货':'发货'}
async function load(){const seq=++loadSequence;loading.value=true;try{const r=(await request.get('/fulfillment/page',{params:{kind:tab.value,page:page.value,pageSize:pageSize.value,keyword:tab.value==='orders'?keyword.value:''}})).data;if(seq!==loadSequence)return;data.value={canShip:r.canShip,orders:tab.value==='orders'?r.items:[],inspections:tab.value==='returns'?r.items:[]};stockRows.value=tab.value==='stock'?r.items:[];total.value=r.total;if(page.value!==r.page)page.value=r.page;error.value=''}catch{if(seq===loadSequence)error.value='发货数据加载失败，请刷新重试'}finally{if(seq===loadSequence)loading.value=false}}
async function open(id){try{detail.value=(await request.get(`/fulfillment/orders/${id}`)).data;lines.value=(detail.value.reservations||[]).map(r=>({...r,send:0}));Object.assign(form,{carrier:'',trackingNo:'',remark:'',requestKey:requestKey()});visible.value=true}catch{}}
async function ship(){const items=lines.value.filter(l=>l.send>0).map(l=>({productId:l.product_id,quantity:l.send}));if(!items.length||!form.carrier.trim()||!form.trackingNo.trim()){ElMessage.warning('请选择发货数量并填写物流公司和运单号');return}busy.value=true;try{await request.post(`/fulfillment/orders/${detail.value.id}/shipments`,{...form,items});ElMessage.success('发货成功');await open(detail.value.id);await load()}catch{}finally{busy.value=false}}
async function receive(row){try{await ElMessageBox.confirm('确认客户已收到该批商品？','登记签收');busy.value=true;await request.post(`/fulfillment/orders/${detail.value.id}/shipments/${row.id}/receive`);await open(detail.value.id);await load()}catch{}finally{busy.value=false}}
function openInspection(row){Object.assign(inspection,{...row,expectedRevision:row.inspection_revision,reason:'',items:row.items.map(i=>({...i,receivedQuantity:i.received_quantity??0,goodQuantity:i.good_quantity??0}))});inspectionVisible.value=true}
async function inspect(){if(!inspection.reason.trim()){ElMessage.warning('请填写验收说明');return}busy.value=true;try{await request.post(`/fulfillment/orders/${inspection.order_id}/returns/${inspection.id}/inspect`,{reason:inspection.reason,expectedRevision:inspection.expectedRevision,items:inspection.items.map(i=>({productId:i.product_id,receivedQuantity:i.receivedQuantity,goodQuantity:i.goodQuantity}))});inspectionVisible.value=false;ElMessage.success(inspection.items.every(i=>i.receivedQuantity===i.quantity)?'验收完成，已进入退款授权流程':'已暂存收货差异，待收齐后完成验收');await load()}catch{}finally{busy.value=false}}
onMounted(async()=>{await load();if(route.query.orderId)await open(route.query.orderId)})
</script>
<style scoped>.operations{background:white;padding:24px;border-radius:12px;min-width:0}.heading{display:flex;align-items:center;justify-content:space-between;gap:16px}.heading p{color:#718096}.search{max-width:380px;margin:16px 0}.shipment-form{margin:20px 0;max-width:600px}h1{margin:0} :deep(.el-alert){margin:16px 0}</style>


