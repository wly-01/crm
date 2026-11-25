<template>
 <div v-loading="loading">
  <BusinessHeader title="订单回款与应收" description="按订单核对成交、退货减免、实际收退款和剩余应收；历史合同回款需财务核实后关联。"><el-button @click="load">刷新</el-button></BusinessHeader>
  <div class="business-stat-grid"><div v-for="f in figures" :key="f.label" class="business-stat"><div class="business-stat-label">{{f.label}}</div><div class="business-stat-value">¥{{money(f.value)}}</div><div class="business-stat-note">当前账号可见的已确认订单</div></div></div>
  <el-alert v-if="overdue.length || soon.length" :title="'逾期 '+overdue.length+' 单，7天内到期 '+soon.length+' 单。未约定收款期限的订单不自动判为逾期。'" :closable="false" type="warning" style="margin-bottom:16px"/>
  <div class="toolbar"><el-input v-model="search" placeholder="搜索订单 / 客户" clearable style="width:290px" @input="page=1"/><el-select v-model="status" clearable placeholder="全部收款状态" style="width:150px" @change="page=1"><el-option v-for="s in ['待回款','部分回款','已逾期','已结清','待退余款','待核对']" :key="s" :value="s" :label="s"/></el-select><el-checkbox v-model="onlySoon" @change="page=1">7天内到期</el-checkbox></div>
  <el-table :data="filtered.slice((page-1)*10,page*10)" stripe><el-table-column prop="order_no" label="订单编号" min-width="220"/><el-table-column prop="customer_name" label="客户" min-width="200"/><el-table-column label="成交 / 退货" width="145"><template #default="{row}">¥{{money(row.payable_amount)}}<p class="business-secondary">退货 ¥{{money(row.returned_amount)}}</p></template></el-table-column><el-table-column label="实际已收 / 已退" width="150"><template #default="{row}">¥{{money(row.received_amount)}}<p class="business-secondary">已退 ¥{{money(row.refunded_amount)}}</p></template></el-table-column><el-table-column label="剩余应收" width="125"><template #default="{row}"><strong>¥{{money(row.outstanding_amount)}}</strong></template></el-table-column><el-table-column label="收款期限" width="130"><template #default="{row}">{{formatDate(row.payment_due_date,'未约定')}}</template></el-table-column><el-table-column label="状态" width="110"><template #default="{row}"><el-tag :type="row.payment_status==='已逾期'?'danger':row.due_soon?'warning':'info'">{{row.payment_status}}</el-tag></template></el-table-column><el-table-column label="操作" width="110" fixed="right"><template #default="{row}"><el-button type="primary" link @click="open(row)">账务明细</el-button></template></el-table-column></el-table>
  <el-pagination v-model:current-page="page" :total="filtered.length" :page-size="10" layout="total,prev,pager,next" background style="margin-top:20px;justify-content:flex-end"/>
  <el-dialog v-model="visible" :title="selected?.order_no+' · 账务明细'" width="1150px" destroy-on-close><OrderAccount v-if="selected" :order-id="selected.id" @changed="load"/></el-dialog>
 </div>
</template>
<script setup>
import {formatDate} from '@/utils/date-time'
import {ref,computed,onMounted} from 'vue'
import request from '@/utils/request'
import BusinessHeader from '@/components/BusinessHeader.vue'
import OrderAccount from './OrderAccount.vue'
import {money} from './pricing-display'
const rows=ref([]),loading=ref(false),search=ref(''),status=ref(''),onlySoon=ref(false),page=ref(1),visible=ref(false),selected=ref(null)
const active=computed(()=>rows.value.filter(r=>r.status==='已确认'))
const sum=(rows,key)=>rows.reduce((s,r)=>s+Number(r[key]||0),0)
const overdue=computed(()=>active.value.filter(r=>r.payment_status==='已逾期')),soon=computed(()=>active.value.filter(r=>r.due_soon))
const figures=computed(()=>[{label:'净销售额',value:sum(active.value,'net_amount')},{label:'实际回款',value:sum(active.value,'received_amount')},{label:'剩余应收',value:sum(active.value,'outstanding_amount')},{label:'逾期应收',value:sum(overdue.value,'outstanding_amount')}])
const filtered=computed(()=>active.value.filter(r=>(!search.value || (r.order_no+r.customer_name).includes(search.value)) && (!status.value || r.payment_status===status.value) && (!onlySoon.value || r.due_soon)))
async function load(){loading.value=true;try{rows.value=(await request.get('/sales-orders/accounts')).data}finally{loading.value=false}}
function open(row){selected.value=row;visible.value=true}
onMounted(load)
</script>
<style scoped>.toolbar{display:flex;gap:16px;align-items:center;margin:20px 0;flex-wrap:wrap}</style>
