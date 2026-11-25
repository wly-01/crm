<template>
 <div v-loading="loading">
  <el-alert title="仅处理已实际发货的商品。退货按原成交金额分摊退货减免，合格品验收后入库；结算时区分冲减欠款和实际退款。" type="info" :closable="false"/>
  <div class="summary"><span>订单成交 ¥{{money(order.payable_amount)}}</span><span>已登记退款 <strong>¥{{money(order.refunded_amount)}}</strong></span><span>退货后净销售额 ¥{{money(Number(order.payable_amount)-Number(data.returnedAmount||0))}}</span></div>
  <el-tooltip :content="applyReason" :disabled="!applyReason" placement="top"><span><el-button v-if="data.rights?.apply && order.status==='已确认'" type="primary" :disabled="!!applyReason" @click="openApply">申请部分退货</el-button></span></el-tooltip>
  <p v-if="applyReason" class="note" role="status">{{applyReason}} <el-button v-if="noShipment && order.status==='已确认'" link type="primary" @click="emit('open-shipping')">前往发货与物流</el-button><el-button v-if="loadError" link type="primary" @click="load">重新读取</el-button></p>
  <el-table v-if="data.options?.length && order.status==='已确认'" :data="data.options" size="small" style="margin-top:16px"><el-table-column prop="product_name" label="商品" min-width="220"/><el-table-column prop="shipped_quantity" label="实际已发货"/><el-table-column prop="claimed_quantity" label="已申请退货（不含驳回）"/><el-table-column label="当前可退"><template #default="{row}">{{Number(row.shipped_quantity)-Number(row.claimed_quantity)}}</template></el-table-column></el-table>
  <p v-if="data.pending" class="note">该订单已有进行中的退货，请先处理完成；驳回后可重新申请。</p>
  <p v-if="data.priceLocked" class="note">已有有效退货记录，订单价格已锁定，避免退款金额发生变化。</p>
  <el-empty v-if="!data.records?.length" description="暂无退货退款记录" :image-size="60"/>
  <el-card v-for="r in data.records" :key="r.id" shadow="never" class="record" :id="'return-'+r.id" :class="{focused:String(r.id)===focusReturnId}">
   <div class="heading"><strong>{{r.return_no}}</strong><el-tag :type="r.status==='已完成'?'success':r.status==='已驳回'?'info':'warning'">{{r.status==='待退款'?'待结算':r.status}}</el-tag><span>退货减免 ¥{{money(r.refund_amount)}}</span></div>
   <p class="note">申请人：{{r.applicant_name}}　申请时间：{{time(r.created_at)}}　原因：{{r.reason}}</p>
   <el-table :data="r.items" size="small"><el-table-column prop="product_name" label="退货商品" min-width="220"/><el-table-column prop="quantity" label="退回数量" width="100"/><el-table-column label="实际收到" width="100"><template #default="{row}">{{row.received_quantity??'未登记'}}</template></el-table-column><el-table-column label="合格入库" width="100"><template #default="{row}">{{row.good_quantity??'未验收'}}</template></el-table-column><el-table-column label="不合格品" width="100"><template #default="{row}">{{row.bad_quantity??'未验收'}}</template></el-table-column><el-table-column label="最终核定数量" width="115"><template #default="{row}">{{row.settled_quantity??'—'}}</template></el-table-column><el-table-column label="退款金额" width="120"><template #default="{row}">¥{{money(row.refund_amount)}}</template></el-table-column></el-table>
   <div class="actions"><ReturnDifference :key="`${r.id}-${r.status}-${r.inspection_revision}`" :base-url="`${url()}/${r.id}`" @changed="load();emit('changed')"/><template v-if="r.canReview && r.status==='待审核' && (data.admin || r.applicant_id!==data.employeeId)"><el-button type="success" plain :disabled="busy" @click="openReview(r,true)">审核通过</el-button><el-button type="danger" plain :disabled="busy" @click="openReview(r,false)">驳回申请</el-button></template><el-button v-if="data.rights?.inspect && r.status==='待收货'" type="primary" plain :disabled="busy" @click="openInspect(r)">收货验收</el-button><el-button v-if="r.refundApproval?.canView && r.status==='待退款'" type="primary" plain @click="openApproval(r.refundApproval.id)">退款授权：{{r.refundApproval.status}}</el-button><el-button v-if="r.reviewApproval?.canView && r.status==='待审核'" plain @click="openApproval(r.reviewApproval.id)">查看退货审批</el-button><el-button v-if="data.rights?.refund && r.status==='待退款'" type="warning" plain :disabled="busy || (!data.admin && r.refundApproval?.status!=='已通过')" @click="openRefund(r)">{{Number(r.refund_amount)===0?'登记结算':'办理退货结算'}}</el-button><span v-if="r.status==='待审核' && !data.admin && r.applicant_id===data.employeeId" class="note">申请人不能审核自己的申请。</span></div>
   <el-alert v-if="r.refund" :title="'结算已登记：实际退款 ¥'+money(r.refund.amount)+'，冲减欠款 ¥'+money(r.refund.credit_amount)+' · '+r.refund.method+' · 凭证 '+r.refund.reference_no+' · '+r.refund.operator_name+' · '+time(r.refund.created_at)" type="success" :closable="false"/>
   <el-button v-if="r.refund?.id" link type="primary" @click="attachmentId=r.refund.id;attachmentsVisible=true">退款 / 结算凭证附件</el-button>
   <el-collapse><el-collapse-item title="查看完整处理记录" :name="r.id"><el-timeline><el-timeline-item v-for="e in r.events" :key="e.id" :timestamp="time(e.created_at)"><strong>{{e.action}}</strong> · {{e.operator_name}}<p>{{e.reason}}</p></el-timeline-item></el-timeline></el-collapse-item></el-collapse>
  </el-card>

  <el-dialog v-model="appVisible" title="申请退货" width="850px" append-to-body>
   <el-alert title="本次只选择实际要退回的数量；金额由后端按历史成交金额计算，套餐和满减优惠也会分摊到商品。" type="info" :closable="false"/>
   <el-table :data="application.items" style="margin:16px 0"><el-table-column prop="name" label="商品" min-width="220"/><el-table-column prop="available" label="可退数量" width="100"/><el-table-column label="本次退货" width="190"><template #default="{row}"><el-input-number v-model="row.quantity" :min="0" :max="row.available" :precision="0" @change="quote=null"/></template></el-table-column></el-table>
   <el-input v-model="application.reason" type="textarea" placeholder="填写退货原因" maxlength="500" show-word-limit/>
   <div class="actions"><el-button :loading="busy" @click="preview">计算退款金额</el-button><strong v-if="quote">本次退货减免 ¥{{money(quote.amount)}}</strong></div>
   <el-table v-if="quote" :data="quote.items" size="small"><el-table-column prop="productName" label="商品"/><el-table-column prop="quantity" label="退货数量"/><el-table-column label="应退金额"><template #default="{row}">¥{{money(row.amount)}}</template></el-table-column></el-table>
   <template #footer><el-button @click="appVisible=false">取消</el-button><el-button type="primary" :loading="busy" :disabled="!quote" @click="apply">确认提交申请</el-button></template>
  </el-dialog>
  <el-dialog v-model="reviewVisible" :title="reviewForm.approved?'审核通过':'驳回退货申请'" width="550px" append-to-body><p>退货减免 ¥{{money(current?.refund_amount)}}</p><el-input v-model="reviewForm.reason" type="textarea" placeholder="填写审核意见" maxlength="500" show-word-limit/><template #footer><el-button @click="reviewVisible=false">取消</el-button><el-button type="primary" :loading="busy" @click="review">确认审核</el-button></template></el-dialog>
  <el-dialog v-model="inspectVisible" title="退货收货验收" width="min(1050px,95vw)" append-to-body><ReturnInspectionTable :items="inspection.items"/><el-input v-model="inspection.reason" type="textarea" placeholder="填写验收结果、不合格品情况及处理说明" maxlength="500" show-word-limit/><template #footer><el-button :disabled="busy" @click="inspectVisible=false;load()">关闭并刷新</el-button><el-button type="primary" :loading="busy" @click="inspect">{{ inspection.items.every(i=>i.receivedQuantity===i.quantity)?'确认收齐并入库':'暂存收货差异' }}</el-button></template></el-dialog>
  <el-dialog v-model="refundVisible" title="退货结算" width="580px" append-to-body><el-alert title="须先取得退款授权。先冲减未收货款；如需实际退款，可在已收款范围内调整。这里仅登记结果，不会自动转账。" type="warning" :closable="false"/><el-form label-width="110px" style="margin-top:20px"><el-form-item label="退货减免"><strong>¥{{money(current?.refund_amount)}}</strong></el-form-item><el-form-item label="实际退款"><el-input-number v-model="refundForm.cashAmount" :min="Number(current?.settlement?.minCash||0)" :max="Number(current?.settlement?.maxCash||0)" :precision="2" @change="refundForm.method=refundForm.cashAmount>0?'银行转账':'无需付款'"/></el-form-item><el-form-item label="冲减欠款">¥{{money(Number(current?.refund_amount||0)-Number(refundForm.cashAmount||0))}}</el-form-item><el-form-item label="退款方式"><el-select v-model="refundForm.method"><el-option v-for="m in Number(refundForm.cashAmount)===0?['无需付款']:['银行转账','原路退回','现金']" :key="m" :value="m" :label="m"/></el-select></el-form-item><el-form-item label="凭证编号" required><el-input v-model="refundForm.referenceNo" maxlength="100" :placeholder="refundForm.cashAmount>0?'实际退款流水号':'本次冲减欠款的结算凭证编号'"/></el-form-item><el-form-item label="登记说明" required><el-input v-model="refundForm.reason" type="textarea" maxlength="500" show-word-limit/></el-form-item></el-form><template #footer><el-button @click="refundVisible=false">取消</el-button><el-button type="primary" :loading="busy" @click="refund">确认结算已完成</el-button></template></el-dialog>
 <el-drawer v-model="attachmentsVisible" title="退款及冲减欠款凭证附件" size="95%" append-to-body destroy-on-close><BusinessAttachments v-if="attachmentsVisible" target-type="REFUND" :target-id="attachmentId"/></el-drawer>
 </div>
</template>
<script setup>
import {formatDateTime} from '@/utils/date-time'
import ReturnDifference from '@/components/ReturnDifference.vue'
import ReturnInspectionTable from '@/components/ReturnInspectionTable.vue'
import {ref,reactive,computed,watch,nextTick} from 'vue'
import {ElMessage,ElMessageBox} from 'element-plus'
import request from '@/utils/request'
import BusinessAttachments from '@/components/BusinessAttachments.vue'
const attachmentsVisible=ref(false),attachmentId=ref()
import {money} from './pricing-display'
import {returnAvailability} from './return-availability'
import {useRoute,useRouter} from 'vue-router'
const route=useRoute(),router=useRouter()
function openApproval(id){router.push({path:"/approval",query:{approvalId:id}})}
const focusReturnId=computed(()=>String(route.query.returnId||''))
async function focusReturn(){await nextTick();if(/^[1-9][0-9]*$/.test(focusReturnId.value))document.getElementById('return-'+focusReturnId.value)?.scrollIntoView({block:'center',behavior:'smooth'})}
watch(focusReturnId,focusReturn)
const props=defineProps({order:{type:Object,required:true}}),emit=defineEmits(['changed','open-shipping'])
const loadError=ref('')
const data=ref({}),loading=ref(false),busy=ref(false),appVisible=ref(false),reviewVisible=ref(false),inspectVisible=ref(false),refundVisible=ref(false),quote=ref(null),current=ref(null)
const application=reactive({items:[],reason:''}),reviewForm=reactive({}),inspection=reactive({items:[]}),refundForm=reactive({})
const url=()=>'/sales-orders/'+props.order.id+'/returns'
const time=formatDateTime
const available=computed(()=>(data.value.options||[]).filter(p=>p.shipped_quantity>p.claimed_quantity))
const applyReason=computed(()=>returnAvailability(props.order,data.value,loading.value,loadError.value))
const noShipment=computed(()=>data.value.options?.length && !data.value.options.some(p=>Number(p.shipped_quantity)>0))
async function load(){loading.value=true;loadError.value='';try{data.value=(await request.get(url())).data;await focusReturn()}catch(e){loadError.value=e.message}finally{loading.value=false}}
function openApply(){Object.assign(application,{requestKey:crypto.randomUUID(),reason:'',items:available.value.map(p=>({productId:p.product_id,name:p.product_name,quantity:0,available:p.shipped_quantity-p.claimed_quantity}))});quote.value=null;appVisible.value=true}
const payload=()=>({requestKey:application.requestKey,reason:application.reason,items:application.items.filter(i=>i.quantity>0).map(i=>({productId:i.productId,quantity:i.quantity})),expectedAmount:quote.value?.amount})
async function preview(){busy.value=true;quote.value=null;try{quote.value=(await request.post(url()+'/preview',payload())).data}finally{busy.value=false}}
function reasonValid(reason){if(!reason?.trim()){ElMessage.warning('请填写原因或处理说明');return false}return true}
async function complete(path,body,close){busy.value=true;try{await request.post(url()+path,body);close();ElMessage.success('处理结果已记录');await load();emit('changed')}finally{busy.value=false}}
async function apply(){if(!reasonValid(application.reason))return;await complete('',payload(),()=>appVisible.value=false)}
function openReview(r,approved){current.value=r;Object.assign(reviewForm,{approved,reason:'',expectedStep:r.reviewApproval?.currentStep||undefined});reviewVisible.value=true}
async function review(){if(!reasonValid(reviewForm.reason))return;await complete('/'+current.value.id+'/review',reviewForm,()=>reviewVisible.value=false)}
function openInspect(r){current.value=r;Object.assign(inspection,{expectedRevision:r.inspection_revision,reason:'',items:r.items.map(i=>({productId:i.product_id,product_name:i.product_name,quantity:i.quantity,receivedQuantity:i.received_quantity??0,goodQuantity:i.good_quantity??0}))});inspectVisible.value=true}
async function inspect(){if(!reasonValid(inspection.reason))return;try{await ElMessageBox.confirm(inspection.items.every(i=>i.receivedQuantity===i.quantity)?'确认全部收齐且验收数量无误？合格品将一次入库。':'尚未收齐，本次仅暂存累计数量，不入库也不发起退款，确认保存？','确认验收')}catch{return}try{await complete('/'+current.value.id+'/inspect',inspection,()=>inspectVisible.value=false)}catch{}}
function openRefund(r){current.value=r;Object.assign(refundForm,{cashAmount:Number(r.settlement.defaultCash),method:Number(r.settlement.defaultCash)===0?'无需付款':'银行转账',referenceNo:'',reason:''});refundVisible.value=true}
async function refund(){if(!reasonValid(refundForm.reason) || !reasonValid(refundForm.referenceNo))return;try{await ElMessageBox.confirm('确认实际退款 ¥'+money(refundForm.cashAmount)+'，冲减欠款 ¥'+money(Number(current.value.refund_amount)-Number(refundForm.cashAmount))+'，且凭证核对无误？','确认退款登记')}catch{return}await complete('/'+current.value.id+'/refund',refundForm,()=>refundVisible.value=false)}
watch(()=>props.order.id,()=>{appVisible.value=reviewVisible.value=inspectVisible.value=refundVisible.value=false;load()},{immediate:true})
</script>
<style scoped>.summary,.heading,.actions{display:flex;gap:16px;align-items:center;flex-wrap:wrap;margin:16px 0}.note{color:#909399;font-size:13px;line-height:1.8}.record{margin:18px 0}.record.focused{border:2px solid var(--el-color-primary)}.heading{margin-top:0}</style>
