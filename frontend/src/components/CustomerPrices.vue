<template>
 <div v-loading="loading"><el-alert v-if="error" :title="error" type="error" :closable="false"/><template v-if="compact"><span v-if="last" class="reference">上次成交参考：¥{{money(last.amount/last.quantity)}} / {{last.unit||'件'}}，数量 {{last.quantity}}，日期 {{formatDate(last.order_date)}}<span v-if="last.returned">（该订单存在退货）</span></span><span v-else class="reference">{{error?'历史价格加载失败':'暂无该商品历史成交价'}}</span></template><template v-else>
 <p>记录已确认订单的实际成交价格；优惠分摊已计入。历史改价版本保留，取消订单不作为下次报价参考。</p><div class="toolbar"><el-input v-model="keyword" clearable placeholder="搜索商品 / 订单编号" style="max-width:360px"/><el-button @click="load">刷新</el-button></div>
 <el-table :data="filtered" stripe><el-table-column prop="product_name" label="商品" min-width="180"/><el-table-column prop="unit" label="单位" width="70"/><el-table-column prop="quantity" label="数量" width="90"/><el-table-column prop="original_price" label="原单价" width="100"/><el-table-column label="成交单价" width="120"><template #default="{row}">¥{{money(Number(row.payable_amount)/row.quantity)}}</template></el-table-column><el-table-column prop="payable_amount" label="本行成交金额" width="130"/><el-table-column prop="bundle_name" label="所属套餐" min-width="130"/><el-table-column prop="order_date" label="订单日期" width="120" :formatter="dateCell"/><el-table-column label="订单编号" min-width="200"><template #default="{row}"><el-button link type="primary" @click="router.push({path:'/order/sales',query:{orderId:row.order_id}})">{{row.order_no}}</el-button></template></el-table-column><el-table-column label="状态" min-width="170"><template #default="{row}">{{row.status}} · {{Number(row.current_version)?'当前价格':'历史改价版本'}}{{Number(row.returned_amount)>0?' · 存在退货':''}}</template></el-table-column><el-table-column prop="reason" label="价格说明" min-width="170" show-overflow-tooltip/></el-table>
 </template></div>
</template>
<script setup>
import {formatDate,dateCell} from '@/utils/date-time'
import {ref,computed,watch} from 'vue'
import {useRouter} from 'vue-router'
import request from '@/utils/request'
const props=defineProps({customerId:[Number,String],productId:[Number,String],compact:Boolean}),router=useRouter(),rows=ref([]),loading=ref(false),error=ref(''),keyword=ref('');let generation=0
const money=v=>Number(v||0).toFixed(4).replace(/0+$/,'').replace(/\.$/,'')
const filtered=computed(()=>rows.value.filter(r=>`${r.product_name} ${r.order_no}`.includes(keyword.value.trim())))
const last=computed(()=>{const selected=rows.value.filter(r=>String(r.product_id)===String(props.productId)&&r.status==='已确认'&&Number(r.current_version));if(!selected.length)return null;const first=selected[0],same=selected.filter(r=>r.source_log_id===first.source_log_id);return {...first,amount:same.reduce((s,r)=>s+Number(r.payable_amount),0),quantity:same.reduce((s,r)=>s+Number(r.quantity),0),returned:Number(first.returned_amount)>0}})
async function load(){const current=++generation;rows.value=[];error.value='';if(!props.customerId)return;loading.value=true;try{const r=await request.get('/sales-orders/customer-prices',{params:{customerId:props.customerId},silent:true});if(current===generation)rows.value=r.data||[]}catch{if(current===generation)error.value='客户历史价格加载失败，请重试'}finally{if(current===generation)loading.value=false}}
watch(()=>props.customerId,load,{immediate:true})
</script>
<style scoped>.reference{font-size:12px;color:#718096;line-height:1.6}.toolbar{display:flex;gap:12px;margin:16px 0}</style>
