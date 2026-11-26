<template>
 <div class="assistant-quotes">
  <el-radio-group v-model="tab" size="small"><el-radio-button value="history">历史报价</el-radio-button><el-radio-button value="proposals">建议方案</el-radio-button></el-radio-group>
  <template v-if="tab==='history'">
   <p class="note">正式报价按当前权限展示；选择版本查看当时商品与价格，当前库存另列。</p>
   <el-select v-model="selectedQuote" placeholder="选择历史报价" class="full" :loading="loading" @change="selectQuotation"><el-option v-for="q in quotes" :key="q.id" :value="q.id" :label="`${q.name} · ¥${money(q.amount)} · ${q.status}`"/></el-select>
   <el-pagination v-if="quoteTotal>10" v-model:current-page="quotePage" small layout="prev,pager,next" :total="quoteTotal" :page-size="10" @current-change="loadHistory"/>
   <div v-if="quote" class="quote-card"><div class="card-title"><strong>{{quote.name}}</strong><el-tag size="small" :type="quote.historical?'info':'primary'">{{quote.historical?'历史快照':quote.status}}</el-tag></div><p class="note">{{quote.quotation_no}}</p><el-select v-model="revision" size="small" class="full" @change="loadQuote"><el-option v-for="v in quote.versions" :key="v.revision" :value="v.revision" :label="`第${v.revision}版${v.revision===quote.currentRevision?' · 当前版本':''}`"/></el-select><p class="note">有效期：{{formatDate(quote.quotation_date)}} 至 {{formatDate(quote.valid_until)}}</p><div v-for="(line,i) in quote.snapshot.quote.items" :key="i" class="line"><strong>{{line.productName}}</strong><p>{{spec(quote.snapshot,line.productId) || '未填写规格'}} · {{line.quantity}} {{line.unit}}</p><div class="card-title"><span>报价单价 ¥{{money(line.dealPrice)}}</span><b>¥{{money(line.payableAmount)}}</b></div><small>当前可用库存：{{currentStock(line.productId)}}</small></div><div class="total">报价总额 <b>¥{{money(quote.amount)}}</b></div><p class="note">库存查询时间：{{formatDateTime(quote.inventoryQueriedAt)}}。历史报价不代表当前仍可按此价格下单。</p><el-button link type="primary" @click="openFormal(quote.id)">打开正式报价 ↗</el-button></div>
   <el-empty v-if="!quotes.length&&!loading" description="暂无可见报价" :image-size="65"/>
  </template>
  <template v-else>
   <div class="proposal-intro"><p class="note">请在聊天中说明商品、数量、有效期与价格要求，让助手准备建议预览。只有人工确认后才创建正式报价草稿。</p><el-button size="small" :loading="loading" @click="loadProposals">刷新方案</el-button></div>
   <article v-for="p in proposals" :key="p.id" class="quote-card"><div class="card-title"><strong>{{p.request.name}}</strong><el-tag :type="p.status==='saved'?'success':'warning'" size="small">{{p.status==='saved'?'已保存草稿':'待人工确认'}}</el-tag></div><p class="note">建议 #{{p.id}} · 预览第{{p.version}}版 · {{formatDateTime(p.created_at)}}</p><div class="card-title"><span>{{p.preview.snapshot.quote.items.length}} 种商品</span><b class="amount">¥{{money(p.preview.amount)}}</b></div><p v-if="p.preview.warnings.length" class="warning">存在库存或交付待确认事项</p><el-button type="primary" plain size="small" @click="showProposal(p)">{{p.status==='saved'?'查看已保存方案':'核对完整方案'}}</el-button></article>
   <el-pagination v-if="proposalTotal>10" v-model:current-page="proposalPage" small layout="prev,pager,next" :total="proposalTotal" :page-size="10" @current-change="loadProposals"/>
   <el-empty v-if="!proposals.length&&!loading" description="尚未准备建议方案" :image-size="65"/>
  </template>
  <el-dialog v-model="proposalOpen" title="核对报价建议方案" width="min(940px, 94vw)" :close-on-click-modal="false" :close-on-press-escape="!mutating" :show-close="!mutating">
   <template v-if="proposal"><el-alert title="此操作仅保存正式报价草稿，不提交审批、不登记客户接受、不转订单、不占用库存。" type="info" :closable="false"/><div class="proposal-meta"><h3>{{proposal.request.name}}</h3><p>报价日期 {{formatDate(proposal.request.quotationDate)}} · 有效期至 {{formatDate(proposal.request.validUntil)}} · 预览第{{proposal.version}}版</p><p>特殊价格原因：{{proposal.request.reason || '无'}} </p><p>备注：{{proposal.request.remark || '无'}}</p></div><el-alert v-for="(w,i) in proposal.preview.warnings" :key="i" :title="w" type="warning" :closable="false"/><el-table :data="proposal.preview.snapshot.quote.items" max-height="380"><el-table-column prop="productName" label="商品" min-width="160"/><el-table-column label="规格" min-width="130"><template #default="{row}">{{spec(proposal.preview.snapshot,row.productId)||'—'}}</template></el-table-column><el-table-column prop="quantity" label="数量" width="70"/><el-table-column prop="unit" label="单位" width="60"/><el-table-column label="可用库存" width="90"><template #default="{row}">{{snapshotStock(row.productId)}}</template></el-table-column><el-table-column label="单价" width="100"><template #default="{row}">¥{{money(row.dealPrice)}}</template></el-table-column><el-table-column label="金额" width="110"><template #default="{row}">¥{{money(row.payableAmount)}}</template></el-table-column></el-table><div class="total">合计 <b>¥{{money(proposal.preview.amount)}}</b></div><p class="note">核价时间：{{formatDateTime(proposal.preview.calculatedAt)}}。正式保存前会再次核对价格、商品状态与库存变化。</p><el-checkbox v-if="proposal.status==='pending'&&canPrepare" v-model="confirmed">我已核对完整商品、数量、价格、有效期及待确认事项，确认保存草稿</el-checkbox></template>
   <template #footer><el-button :disabled="mutating" @click="proposalOpen=false">关闭</el-button><template v-if="proposal?.status==='pending'&&canPrepare"><el-button :loading="mutating" @click="refreshProposal">重新核价</el-button><el-button type="primary" :loading="mutating" :disabled="!confirmed" @click="saveProposal">确认保存报价草稿</el-button></template><el-button v-if="proposal?.quotation_id" type="primary" @click="openFormal(proposal.quotation_id)">查看正式报价</el-button></template>
  </el-dialog>
 </div>
</template>
<script setup>
import {ref,onMounted,watch} from 'vue'
import {useRouter} from 'vue-router'
import {ElMessage} from 'element-plus'
import request from '@/utils/request'
import {formatDate,formatDateTime} from '@/utils/date-time'
const props=defineProps({sessionId:{type:[Number,String],required:true},busy:Boolean,canPrepare:Boolean})
const emit=defineEmits(['updated'])
const router=useRouter(),tab=ref('history'),loading=ref(false),quotes=ref([]),quoteTotal=ref(0),quotePage=ref(1),selectedQuote=ref(null),revision=ref(null),quote=ref(null),proposals=ref([]),proposalTotal=ref(0),proposalPage=ref(1),proposal=ref(null),proposalOpen=ref(false),confirmed=ref(false),mutating=ref(false)
const base=()=>`/assistant/sessions/${props.sessionId}`
function money(v){return Number(v??0).toFixed(2)}
function spec(snapshot,id){return snapshot?.products?.find(p=>Number(p.id)===Number(id))?.spec}
function currentStock(id){const row=quote.value?.currentInventory?.find(p=>Number(p.productId)===Number(id));return row?.availableStock==null?'未知或无查询权限':row.availableStock}
function snapshotStock(id){const row=proposal.value?.preview.snapshot.products.find(p=>Number(p.id)===Number(id));return row?.available_stock==null?'未知':row.available_stock}
async function loadHistory(){loading.value=true;try{const r=await request.get(base()+'/quotations',{params:{page:quotePage.value,pageSize:10}});quotes.value=r.data.items;quoteTotal.value=r.data.total;if(!quotes.value.some(q=>q.id===selectedQuote.value)){selectedQuote.value=quotes.value[0]?.id||null;revision.value=null;quote.value=null}if(selectedQuote.value)await loadQuote()}catch{}finally{loading.value=false}}
function selectQuotation(){revision.value=null;loadQuote()}
async function loadQuote(){if(!selectedQuote.value)return;try{const r=await request.get(base()+`/quotations/${selectedQuote.value}`,{params:revision.value?{revision:revision.value}:{}});quote.value=r.data;revision.value=r.data.revision}catch{quote.value=null}}
async function loadProposals(){loading.value=true;try{const r=await request.get(base()+'/quote-proposals',{params:{page:proposalPage.value,pageSize:10}});proposals.value=r.data.items;proposalTotal.value=r.data.total}catch{}finally{loading.value=false}}
function showProposal(p){if(mutating.value)return;proposal.value=p;confirmed.value=false;proposalOpen.value=true}
async function refreshProposal(){if(mutating.value)return;mutating.value=true;try{const r=await request.post(base()+`/quote-proposals/${proposal.value.id}/refresh`,{expectedVersion:proposal.value.version,confirmed:false});proposal.value=r.data;confirmed.value=false;await loadProposals();emit('updated');ElMessage.success('已重新核价，请再次核对并勾选确认')}catch{confirmed.value=false}finally{mutating.value=false}}
async function saveProposal(){if(!confirmed.value||mutating.value)return;mutating.value=true;try{const r=await request.post(base()+`/quote-proposals/${proposal.value.id}/confirm`,{expectedVersion:proposal.value.version,confirmed:true});proposal.value={...proposal.value,status:'saved',quotation_id:r.data.id};confirmed.value=false;await loadProposals();emit('updated');ElMessage.success('已保存为正式报价草稿，后续仍需提交审批')}catch{confirmed.value=false}finally{mutating.value=false}}
function openFormal(id){router.push({path:'/order/quotations',query:{quotationId:id}})}
watch(tab,t=>{if(t==='proposals')loadProposals();else loadHistory()})
watch(()=>props.busy,(now,old)=>{if(old&&!now){loadProposals();if(tab.value==='history')loadHistory()}})
onMounted(()=>{loadHistory();loadProposals()})
</script>
<style scoped>
.assistant-quotes{font-size:13px}.note{font-size:12px;line-height:1.8;color:#8a9aac;overflow-wrap:anywhere}.full{width:100%}.quote-card{border:1px solid #e1e9f3;border-radius:12px;padding:15px;margin-top:16px}.card-title{display:flex;align-items:center;justify-content:space-between;gap:10px}.card-title strong{overflow-wrap:anywhere}.line{padding:14px 0;border-bottom:1px solid #edf1f6}.line p{font-size:12px;color:#8a9aac;line-height:1.7}.line small{display:block;margin-top:10px;color:#8a9aac}.total{display:flex;justify-content:space-between;align-items:center;margin:18px 0;color:#6f8298}.total b{color:#438be3;font-size:21px}.amount{font-size:18px;color:#438be3}.warning{color:#c5933b;font-size:12px}.proposal-intro{margin-top:14px}.proposal-meta{margin:18px 0;font-size:13px;line-height:1.8}.proposal-meta p{overflow-wrap:anywhere}.el-alert+.el-alert{margin-top:8px}:deep(.el-checkbox){height:auto;white-space:normal}:deep(.el-checkbox__label){white-space:normal;line-height:1.8}
</style>
