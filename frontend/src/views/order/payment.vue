<template>
 <div class="business-page"><el-button @click="creditVisible=true" style="margin-bottom:16px">客户授信与账期</el-button><el-tabs v-model="tab"><el-tab-pane label="订单回款与应收" name="orders"><ReceivablesBoard/></el-tab-pane><el-tab-pane label="历史合同回款" name="legacy" lazy><el-alert title="保留原有合同回款，不自动推定归属销售订单。财务可在订单账务明细中核实并关联；此处不与订单汇总重复相加。" type="info" :closable="false"/><el-table :data="legacy" stripe style="margin-top:20px"><el-table-column prop="contractNo" label="合同编号"/><el-table-column prop="customer" label="客户" min-width="220"/><el-table-column label="原应收"><template #default="{row}">¥{{money(row.total)}}</template></el-table-column><el-table-column label="原已收"><template #default="{row}">¥{{money(row.received)}}</template></el-table-column><el-table-column prop="status" label="原记录状态"/><el-table-column prop="dueDate" label="原约定日期" :formatter="dateCell"/><el-table-column label="订单关联"><template #default="{row}">{{row.linkedOrderId?'已关联订单 #'+row.linkedOrderId:'未关联'}}</template></el-table-column></el-table></el-tab-pane></el-tabs><el-drawer v-model="creditVisible" title="客户授信、账期与风险" size="95%" destroy-on-close><CreditBoard v-if="creditVisible"/></el-drawer></div>
</template>
<script setup>
import {dateCell} from '@/utils/date-time'
import {ref,onMounted,watch} from 'vue'
import request from '@/utils/request'
import ReceivablesBoard from './components/ReceivablesBoard.vue'
import CreditBoard from '../customer/CreditBoard.vue'
import {money} from './components/pricing-display'
const tab=ref('orders'),legacy=ref([])
const creditVisible=ref(false)
async function loadLegacy(){legacy.value=(await request.get('/payments')).data}
watch(tab,v=>{if(v==='legacy')loadLegacy()})
onMounted(loadLegacy)
</script>
