<template>
  <div class="page">
    <el-card shadow="never">
      <div class="toolbar">
        <el-input v-model="keyword" placeholder="搜索线索池线索" :prefix-icon="Search" clearable style="width: 240px" @keyup.enter="load" />
        <el-button type="primary" :icon="Refresh" @click="load">刷新</el-button>
        <LeadBatchTransfer v-if="canManage" :ids="selectedLeads" from-pool @done="load" />
        <el-button v-if="canBatchClaim" type="primary" :disabled="!selectedLeads.length" :loading="claiming" @click="batchClaim">批量领取（{{ selectedLeads.length }}）</el-button>
      </div>

      <el-alert :title="canManage ? '运营人员可将池内线索分配给在职销售；离职释放线索需优先分配。' : userStore.userInfo?.roleCodes?.some(c=>['ROLE_SALES_MANAGER','ROLE_SALES_DIRECTOR'].includes(c)) ? '销售经理、销售总监可查看线索池，分配操作由运营人员负责。' : '仅显示无人跟进超期线索，可领取后自行跟进。'" type="info" :closable="false" show-icon class="tip" />

      <el-table :data="pagedPool" stripe v-loading="loading" @filter-change="applyFilters" @selection-change="rows=>selectedLeads=rows.map(r=>r.id)">
        <el-table-column v-if="canManage || canBatchClaim" type="selection" width="45" :selectable="row=>row.status!=='已转化' && (canManage || canClaim(row))" />
        <el-table-column prop="name" label="线索名称" min-width="160" />
        <el-table-column prop="company" label="公司" min-width="160" />
        <el-table-column prop="contact" label="联系方式" width="140" />
        <el-table-column column-key="source" prop="source" label="来源" width="110" :filters="sourceFilters" :filter-method="filterSource" />
        <el-table-column prop="enterPoolTime" label="进入线索池时间" width="170" sortable  :formatter="dateTimeCell"/>
        <el-table-column column-key="poolReason" prop="poolReason" label="进入原因" min-width="140" :filters="reasonFilters" :filter-method="filterReason" />
        <el-table-column label="操作" width="120" fixed="right">
          <template #default="{ row }">
            <LeadBatchTransfer v-if="canManage" :ids="[row.id]" from-pool single @done="load" />
            <el-button v-if="canClaim(row)" size="small" type="primary" link @click="claim(row)">领取</el-button>
          </template>
        </el-table-column>
      </el-table>

      <el-pagination v-model:current-page="page" class="pager" background layout="total, prev, pager, next" :total="filteredPool.length" :page-size="10" />
    </el-card>
  </div>
</template>

<script setup>
import {dateTimeCell} from '@/utils/date-time'
import LeadBatchTransfer from '@/components/LeadBatchTransfer.vue'
const selectedLeads=ref([])
import { ref, computed, watch, onMounted } from 'vue'
import {useRoute} from 'vue-router'
const route=useRoute()
import {useUserStore} from '@/store/user'
const userStore=useUserStore()
const canManage=computed(()=>userStore.userInfo?.roleCodes?.some(c=>['ROLE_ADMIN','ROLE_OPERATOR'].includes(c)))
const canClaim=row=>userStore.userInfo?.roleCodes?.includes('ROLE_ADMIN') || (!userStore.userInfo?.roleCodes?.some(c=>['ROLE_OPERATOR','ROLE_SALES_MANAGER','ROLE_SALES_DIRECTOR'].includes(c)) && userStore.userInfo?.roleCodes?.some(c=>['ROLE_SALESPERSON','ROLE_SALES'].includes(c)) && row.poolReason==='无人跟进超期')
import { ElMessage, ElMessageBox } from 'element-plus'
import { Search, Refresh } from '@element-plus/icons-vue'
import { listLeadPool, claimLead } from '@/api/business'
import request from '@/utils/request'

const canBatchClaim=computed(()=>userStore.userInfo?.roleCodes?.includes('ROLE_ADMIN') || (!userStore.userInfo?.roleCodes?.some(c=>['ROLE_OPERATOR','ROLE_SALES_MANAGER','ROLE_SALES_DIRECTOR'].includes(c)) && userStore.userInfo?.roleCodes?.some(c=>['ROLE_SALESPERSON','ROLE_SALES'].includes(c))))
const claiming=ref(false)
const batchClaim=async()=>{
  await ElMessageBox.confirm(`确认领取已选的 ${selectedLeads.value.length} 条线索？领取后将归你本人负责。`,'批量领取',{type:'info'})
  claiming.value=true
  try {
    await request.post('/leads/pool/claim',{leadIds:selectedLeads.value})
    ElMessage.success('批量领取成功');selectedLeads.value=[];await load()
  } finally {claiming.value=false}
}
const keyword = ref(String(route.query.keyword||''))
const pool = ref([])
const page=ref(1)
const sourceFilters=computed(()=>[...new Set(pool.value.map(x=>x.source).filter(Boolean))].map(value=>({text:value,value})))
const reasonFilters=computed(()=>[...new Set(pool.value.map(x=>x.poolReason).filter(Boolean))].map(value=>({text:value,value})))
const selectedSources=ref([]),selectedReasons=ref([])
const filteredPool=computed(()=>pool.value.filter(x=>(!selectedSources.value.length || selectedSources.value.includes(x.source)) && (!selectedReasons.value.length || selectedReasons.value.includes(x.poolReason))))
const pagedPool=computed(()=>filteredPool.value.slice((page.value-1)*10,page.value*10))
const filterSource=()=>true,filterReason=()=>true
const applyFilters=filters=>{if(filters.source) selectedSources.value=filters.source;if(filters.poolReason)selectedReasons.value=filters.poolReason;page.value=1}

const loading = ref(false)
const total = ref(0)

const load = async () => {
  loading.value = true
  try {
    const res = await listLeadPool(keyword.value)
    const data = res.data || []
    selectedLeads.value=[]
    pool.value = data
    total.value = data.length
    page.value=1
  } finally {
    loading.value = false
  }
}

const claim = async (row) => {
  await ElMessageBox.confirm(`确定领取线索「${row.name}」吗？领取后该线索将分配给你跟进。`, '领取线索', { type: 'info' })
  await claimLead(row.id)
  ElMessage.success('领取成功')
  load()
}

watch(()=>route.query.keyword,v=>{keyword.value=String(v||'');load()})
onMounted(load)
</script>

<style scoped>
.toolbar { display: flex; gap: 12px; margin-bottom: 16px; }
.tip { margin-bottom: 16px; }
.pager { margin-top: 16px; justify-content: flex-end; }
</style>
