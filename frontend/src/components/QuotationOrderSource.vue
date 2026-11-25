<template><section class="source"><el-form label-width="100px"><el-form-item label="来源报价"><el-select v-model="selected" clearable filterable :loading="loading" placeholder="可选：选择已接受的有效报价" style="width:85%" @change="change"><el-option v-for="q in options" :key="q.id" :value="q.id" :label="`${q.name} · ${q.customer_name} · ${q.quotation_no}`"/></el-select></el-form-item></el-form><el-alert v-if="error" :title="error" type="error" :closable="false"/><template v-if="current"><p>客户：{{current.customer_name}}　报价：{{current.quotation_no}} · 第{{current.revision}}版　有效期：{{formatDate(current.valid_until)}}</p><el-table :data="current.snapshot.quote.items"><el-table-column prop="productName" label="商品"/><el-table-column prop="unit" label="单位"/><el-table-column prop="quantity" label="数量"/><el-table-column prop="dealPrice" label="报价单价"/><el-table-column prop="payableAmount" label="金额"/></el-table><p>合计 ¥{{Number(current.amount).toFixed(2)}}</p><el-alert title="按本报价的商品、数量和单价生成订单草稿；确认订单时再检查库存与授信。关联合同可在订单详情中设置。" type="info" :closable="false"/><el-button type="primary" :loading="busy" @click="convert">按报价生成订单草稿</el-button></template></section></template>
<script setup>
import {formatDate} from '@/utils/date-time'
import {ref,computed,onMounted} from 'vue'
import request from '@/utils/request'
const props=defineProps({customerId:[Number,String]}),emit=defineEmits(['selected','converted']),rows=ref([]),selected=ref(null),loading=ref(false),busy=ref(false),error=ref('')
const options=computed(()=>rows.value.filter(q=>q.canWrite&&q.status==='客户已接受'&&!q.expired&&!q.order_id&&(!props.customerId||String(q.customer_id)===String(props.customerId)))),current=computed(()=>rows.value.find(q=>q.id===selected.value))
function change(){emit('selected',current.value||null)}
async function convert(){if(!current.value)return;busy.value=true;try{const r=await request.post(`/quotations/${current.value.id}/convert`,{expectedRevision:current.value.revision,expectedRound:current.value.approval_round,note:'从销售订单页面选择客户已接受的报价，按原版本生成订单草稿'});emit('converted',r.data)}catch{}finally{busy.value=false}}
onMounted(async()=>{loading.value=true;try{rows.value=(await request.get('/quotations')).data}catch{error.value='来源报价加载失败，请重新打开窗口'}finally{loading.value=false}})
</script>
<style scoped>.source{margin:16px 0}.source :deep(.el-alert){margin:14px 0}</style>
