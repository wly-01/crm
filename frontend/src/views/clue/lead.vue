<template>
  <div class="page business-page">
    <BusinessHeader title="销售线索" description="跟进民宿采购需求，查看线索状态与负责人；运营负责新增线索和线索池分配。">
      <el-button @click="load">刷新</el-button><el-button v-if="canCreate" type="primary" :icon="Plus" @click="openDialog()">新建线索</el-button>
    </BusinessHeader>
    <el-card shadow="never">
      <BusinessTabs v-model="status" :items="leadTabs" @update:model-value="page=1"/>
      <div class="toolbar">
        <el-input v-model="keyword" placeholder="搜索线索 / 民宿 / 联系电话" :prefix-icon="Search" clearable style="width: 240px" @keyup.enter="load" />
        <el-select v-model="source" placeholder="来源" clearable style="width: 160px" @change="load">
          <el-option v-for="s in sources" :key="s" :label="s" :value="s" />
        </el-select>

        <el-button @click="resetFilters">重置筛选</el-button><span class="business-filter-count">共 {{total}} 条线索</span>
        <el-input v-if="canManage" v-model="owner" placeholder="负责人姓名 / 员工编号" clearable @clear="load" @keyup.enter="load" style="width:220px" />
      </div>

      <el-alert v-if="userStore.userInfo?.handoverOnly" title="当前为离职交接模式：只能查看本人的线索并转交给同部门同事。" type="warning" :closable="false" />
      <el-table :data="pagedLeads" stripe v-loading="loading">

        <el-table-column label="线索名称" min-width="250"><template #default="{row}"><div class="business-primary">{{row.name}}</div><p class="business-secondary">线索 #{{row.id}} · {{row.createTime}}</p></template></el-table-column>
        <el-table-column prop="company" label="酒店/民宿" min-width="160" />
        <el-table-column prop="contact" label="联系方式" width="140" />
        <el-table-column prop="source" label="来源" width="130" />
        <el-table-column prop="status" label="状态" width="110">
          <template #default="{ row }">
            <el-tag :type="statusType(row.status)" size="small">{{ row.status }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="ownerName" label="负责人" width="100" />
        <el-table-column v-if="canManage" prop="ownerEmployeeNo" label="员工编号" width="110" />

        <el-table-column label="操作" width="220" fixed="right">
          <template #default="{ row }">
            <el-button v-if="canEdit && row.status!=='已转化'" size="small" type="primary" link @click="openDialog(row)">{{ canManage ? '编辑 / 分配' : '编辑' }}</el-button>
            <el-button v-if="!userStore.userInfo?.handoverOnly && row.status!=='已转化'" size="small" type="success" link @click="convert(row)">转为客户</el-button>
            <el-button v-if="canManage && row.status!=='已转化'" size="small" type="warning" link @click="toPool(row)">入池</el-button>
            <span v-if="row.status==='已转化'" class="business-secondary">已转为客户</span>
            <el-button v-if="canManage" size="small" type="danger" link @click="remove(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <el-pagination class="pager" background layout="total, prev, pager, next" :total="total" :page-size="pageSize" :current-page="page" @current-change="onPage" />
    </el-card>

    <!-- 新建/编辑弹窗 -->
    <el-dialog v-model="dialogVisible" :title="form.id ? '编辑线索' : '新建线索'" width="520px">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
        <el-form-item label="线索名称" prop="name">
          <el-input v-model="form.name" placeholder="如：某某酒店采购需求" />
        </el-form-item>
        <el-form-item label="酒店/民宿">
          <el-input v-model="form.company" placeholder="请输入酒店或民宿名称" />
        </el-form-item>
        <el-form-item label="联系方式">
          <el-input v-model="form.contact" placeholder="请输入联系方式" />
        </el-form-item>
        <el-form-item label="来源">
          <el-select v-model="form.source" placeholder="请选择来源" style="width: 100%">
            <el-option v-for="s in sources" :key="s" :label="s" :value="s" />
          </el-select>
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="form.status" placeholder="请选择状态" style="width: 100%">
            <el-option label="新线索" value="新线索" />
            <el-option label="已联系" value="已联系" />

          </el-select>
        </el-form-item>
        <el-form-item v-if="canManage" label="负责人">
          <el-select v-model="form.ownerId" placeholder="请选择销售人员" clearable>
            <el-option v-for="e in assignees" :key="e.id" :label="e.name" :value="e.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="form.remark" type="textarea" :rows="2" placeholder="备注信息" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="save">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, watch } from 'vue'
import BusinessHeader from '@/components/BusinessHeader.vue'
import BusinessTabs from '@/components/BusinessTabs.vue'
import { useUserStore } from '@/store/user'
const userStore = useUserStore()
const canManage = computed(() => userStore.userInfo?.roleCodes?.some(code => ['ROLE_ADMIN', 'ROLE_OPERATOR', 'ROLE_SALES_MANAGER', 'ROLE_SALES_DIRECTOR'].includes(code)))
const canCreate=computed(()=>userStore.userInfo?.roleCodes?.some(c=>['ROLE_ADMIN','ROLE_OPERATOR'].includes(c)))
const canEdit=computed(()=>canManage.value || userStore.userInfo?.roleCodes?.some(c=>['ROLE_SALESPERSON','ROLE_SALES_MANAGER','ROLE_SALES'].includes(c)))
import { ref, reactive, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Search, Plus } from '@element-plus/icons-vue'
import { listLeads, createLead, updateLead, deleteLead, leadToPool } from '@/api/business'
import { createCustomer } from '@/api/business'
import request from '@/utils/request'
const assignees = ref([])

const route = useRoute()
const router = useRouter()
const keyword = ref('')
const source = ref('')
const owner=ref('')
const status=ref('')
const leads = ref([])
const loading = ref(false)
const filteredLeads=computed(()=>leads.value.filter(l=>(!status.value || l.status===status.value) && (!keyword.value || [l.name,l.company,l.contact].some(v=>v?.includes(keyword.value.trim())))))
const total=computed(()=>filteredLeads.value.length)
const leadTabs=computed(()=>[{value:'',label:'全部线索',count:leads.value.length},...['新线索','已联系','已转化'].map(value=>({value,label:value,count:leads.value.filter(l=>l.status===value).length}))])
watch([keyword,status],()=>{page.value=1})
function resetFilters(){keyword.value='';source.value='';owner.value='';status.value='';page.value=1;load()}
const page = ref(1)
const pageSize = 10
const pagedLeads=computed(()=>filteredLeads.value.slice((page.value-1)*pageSize,page.value*pageSize))

// 酒店/民宿用品业务的线索来源
const sources = ['展会', '酒店集团招标', '连锁民宿', '经销商', '线上平台', '转介绍', '主动开发']

const dialogVisible = ref(false)
const saving = ref(false)
const formRef = ref(null)
const form = reactive({ id: null, name: '', company: '', contact: '', source: '', status: '新线索', ownerName: '', remark: '' })
const rules = { name: [{ required: true, message: '请输入线索名称', trigger: 'blur' }] }

const load = async () => {
  loading.value = true
  try {
    const res = await listLeads({source:source.value,owner:owner.value})
    const data = res.data || []
    leads.value = data

    page.value=Math.max(1,Math.min(page.value,Math.ceil(total.value/pageSize)))
  } finally {
    loading.value = false
  }
}

const onPage = (p) => { page.value = p }

const openDialog = (row) => {
  if(canManage.value) request.get('/leads/assignees').then(res => { assignees.value = res.data })
  form.ownerId = row?.ownerId ?? null
  if (row) {
    Object.assign(form, { id: row.id, name: row.name, company: row.company, contact: row.contact, source: row.source, status: row.status, ownerName: row.ownerName, remark: row.remark })
  } else {
    Object.assign(form, { id: null, name: '', company: '', contact: '', source: '', status: '新线索', ownerName: '', remark: '' })
  }
  dialogVisible.value = true
}

const save = () => {
  formRef.value.validate(async (valid) => {
    if (!valid) return
    saving.value = true
    try {
      const payload = { name: form.name, company: form.company, contact: form.contact, source: form.source, status: form.status, ownerId: form.ownerId, remark: form.remark }
      if (form.id) {
        await updateLead(form.id, payload)
        ElMessage.success('线索已更新')
      } else {
        await createLead(payload)
        ElMessage.success('线索已创建')
      }
      dialogVisible.value = false
      load()
    } finally {
      saving.value = false
    }
  })
}

const convert = async (row) => {
  await ElMessageBox.confirm(`确定将线索「${row.name}」转为客户吗？`, '提示', { type: 'info' })
  try {
    await request.post(`/leads/${row.id}/convert`)
    ElMessage.success('已转为客户')
    load()
  } catch (e) { /* 已提示 */ }
}

const toPool = async (row) => {
  const { value } = await ElMessageBox.prompt('请输入转入线索池的原因', '转入线索池', { inputValue: '无人跟进超期', confirmButtonText: '确定', cancelButtonText: '取消' })
  await leadToPool(row.id, value)
  ElMessage.success('已转入线索池')
  load()
}

const remove = async (row) => {
  await ElMessageBox.confirm(`确定删除线索「${row.name}」吗？`, '提示', { type: 'warning' })
  await deleteLead(row.id)
  ElMessage.success('已删除')
  load()
}

const statusType = (s) => ({ 新线索: 'primary', 已联系: 'warning', 已转化: 'success' }[s] || 'info')

watch(()=>route.query.keyword,v=>{keyword.value=String(v||'');load()})
async function openNew(){if(route.query.action!=='new' || !canCreate.value)return;openDialog();const query={...route.query};delete query.action;await router.replace({query})}
watch(()=>route.query.action,openNew)
onMounted(() => {
  // 从全局搜索跳转过来时，读取 query 中的关键词
  if (route.query.keyword) {
    keyword.value = String(route.query.keyword)
  }
  load()
  openNew()
})
</script>

<style scoped>
.toolbar { display: flex; gap: 12px; margin-bottom: 16px; }
.pager { margin-top: 16px; justify-content: flex-end; }
</style>
