<template>
 <div v-loading="loading">
  <el-alert title="提醒基于采购周期和已保存的下次联系时间实时计算，不会自动发送短信或替你生成沟通记录。" type="info" :closable="false"/>
  <div class="toolbar"><el-select v-model="window" style="width:160px"><el-option label="已到期及近7天" value="soon"/><el-option label="已到期" value="due"/><el-option label="全部计划" value="all"/></el-select><el-button @click="load">刷新</el-button></div>
  <el-tabs v-model="tab"><el-tab-pane :label="'采购补货（'+repurchase.length+'）'" name="plans"><el-table :data="repurchase" stripe><el-table-column prop="customer_name" label="客户" min-width="210"/><el-table-column prop="owner_name" label="负责人" width="110"/><el-table-column prop="product_name" label="产品" min-width="170"/><el-table-column prop="due_date" label="提醒日期" width="120" :formatter="dateCell"/><el-table-column label="距提醒日期" width="110"><template #default="{row}"><el-tag :type="days(row.due_date)<0?'danger':'warning'">{{days(row.due_date)<0?'已超'+Math.abs(days(row.due_date))+'天':days(row.due_date)===0?'今天':days(row.due_date)+'天后'}}</el-tag></template></el-table-column><el-table-column label="操作" width="100"><template #default="{row}"><el-button link type="primary" @click="open(row,'plans')">查看计划</el-button></template></el-table-column></el-table></el-tab-pane>
   <el-tab-pane :label="'下次联系（'+contacts.length+'）'" name="contacts"><el-table :data="contacts"><el-table-column prop="customer_name" label="客户" min-width="210"/><el-table-column prop="owner_name" label="负责人" width="110"/><el-table-column label="下次联系时间" min-width="180"><template #default="{row}">{{formatDateTime(row.next_contact_at)}}</template></el-table-column><el-table-column prop="content" label="上次沟通内容" show-overflow-tooltip min-width="240"/><el-table-column label="操作" width="100"><template #default="{row}"><el-button link type="primary" @click="open(row,'follows')">查看跟进</el-button></template></el-table-column></el-table></el-tab-pane>
  </el-tabs>
 </div>
</template>
<script setup>
import {formatDateTime,dateCell} from '@/utils/date-time'
import {ref,computed,onMounted} from 'vue'
import {useRouter} from 'vue-router'
import request from '@/utils/request'
const emit=defineEmits(['navigate']),router=useRouter(),loading=ref(false),window=ref('soon'),tab=ref('plans'),data=ref({today:'',reminders:[],contacts:[]})
const days=d=>Math.round((Date.parse(String(d).slice(0,10)+'T00:00:00Z')-Date.parse(data.value.today+'T00:00:00Z'))/86400000)
const matches=d=>window.value==='all' || (window.value==='due'?days(d)<=0:days(d)<=7)
const repurchase=computed(()=>data.value.reminders.filter(r=>matches(r.due_date)))
const contacts=computed(()=>data.value.contacts.filter(r=>matches(r.due_date)))
async function load(){loading.value=true;try{data.value=(await request.get('/customers/repurchase-reminders')).data}finally{loading.value=false}}
function open(row,tab){emit('navigate');router.push({path:'/customer/detail/'+row.customer_id,query:{tab}})}
onMounted(load)
</script>
<style scoped>.toolbar{display:flex;gap:14px;margin:20px 0}</style>
