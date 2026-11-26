<template>
  <div class="page business-page">
    <BusinessHeader title="客户列表" description="查看民宿客户档案、真实采购金额及最近下单情况，统一管理跟进与复购提醒。">
      <el-button @click="creditVisible=true">信用与账期</el-button><el-button @click="remindersVisible=true">跟进与复购提醒</el-button><el-button @click="load">刷新</el-button><el-button v-if="scopeInfo.canCreateCustomer" type="primary" :icon="Plus" @click="openDialog()">新增客户</el-button>
    </BusinessHeader>
    <el-alert :title="'当前数据范围：'+(scopeInfo.customer||'正在读取')" type="info" :closable="false" style="margin-bottom:16px"/><el-card shadow="never">
      <BusinessTabs v-model="level" :items="customerTabs" @update:model-value="page=1"/><div class="toolbar">
        <el-input v-model="keyword" placeholder="搜索客户 / 联系人 / 手机号" :prefix-icon="Search" clearable style="width: 240px" @keyup.enter="load" />

        <el-select v-model="industry" placeholder="行业" clearable style="width: 150px" @change="load">
          <el-option v-for="i in industries" :key="i" :label="i" :value="i" />
        </el-select>
        <el-select v-model="ownerFilter" clearable placeholder="全部负责人" style="width:150px"><el-option v-for="name in owners" :key="name" :label="name" :value="name"/></el-select>
        <el-button @click="resetFilters">重置筛选</el-button><span class="business-filter-count">共 {{total}} 位客户</span>
      </div>

      <el-table :data="pagedCustomers" stripe v-loading="loading">
        <el-table-column label="客户名称" min-width="260"><template #default="{row}"><div class="business-identity"><span class="business-avatar">{{row.name?.slice(0,1)}}</span><div><el-button link class="business-primary" @click="router.push('/customer/detail/'+row.id)">{{row.name}}</el-button><p class="business-secondary">客户档案 #{{row.id}} <el-tag v-if="row.vip" type="warning" size="small">VIP</el-tag></p></div></div></template></el-table-column>
        <el-table-column prop="level" label="等级" width="90">
          <template #default="{ row }">
            <el-tag :type="levelType(row.level)" size="small">{{ row.level }} 级</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="净成交额" width="150"><template #default="{row}"><div class="business-primary">¥{{Number(row.purchaseAmount||0).toFixed(2)}}</div><p class="business-secondary">{{row.purchaseCount||0}} 笔已确认订单</p></template></el-table-column>
        <el-table-column prop="lastPurchase" label="最近采购" width="120"/>
        <el-table-column prop="industry" label="行业" width="130" />
        <el-table-column label="联系人" width="170"><template #default="{row}"><div class="business-primary">{{row.contact || '—'}}</div><p class="business-secondary">{{row.phone || '未填写电话'}}</p></template></el-table-column>
        <el-table-column prop="ownerName" label="负责人" width="100" />
        <el-table-column prop="lastFollow" label="最近跟进" width="160"  :formatter="dateTimeCell"/>
        <el-table-column label="操作" width="250" fixed="right">
          <template #default="{ row }">
            <el-button size="small" type="primary" link @click="router.push('/customer/detail/'+row.id)">详情</el-button><el-button size="small" type="primary" link v-if="row.canWrite" @click="openDialog(row)">编辑</el-button>
            <el-button size="small" type="warning" link v-if="row.canWrite" @click="toPool(row)">放公海</el-button>
            <el-button size="small" type="danger" link v-if="row.canWrite" @click="remove(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <el-pagination class="pager" background layout="total, prev, pager, next" :total="total" :page-size="10" v-model:current-page="page" />
    </el-card>

    <el-drawer v-model="remindersVisible" title="客户跟进与复购提醒" size="min(1200px,95vw)"><RemindersBoard v-if="remindersVisible" @navigate="remindersVisible=false"/></el-drawer>
    <el-dialog v-model="dialogVisible" :title="form.id ? '编辑客户' : '新增客户'" width="520px">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
        <el-form-item label="客户名称" prop="name">
          <el-input v-model="form.name" placeholder="请输入酒店 / 民宿名称" />
        </el-form-item>
        <el-form-item label="行业">
          <el-select v-model="form.industry" placeholder="请选择行业" filterable allow-create default-first-option style="width: 100%">
            <el-option v-for="i in industries" :key="i" :label="i" :value="i" />
          </el-select>
        </el-form-item>
        <el-form-item label="客户等级">
          <el-select v-model="form.level" placeholder="请选择等级" style="width: 100%">
            <el-option label="A 级" value="A" />
            <el-option label="B 级" value="B" />
            <el-option label="C 级" value="C" />
          </el-select>
        </el-form-item>
        <el-form-item label="联系人">
          <el-input v-model="form.contact" placeholder="请输入联系人姓名" />
        </el-form-item>
        <el-form-item label="电话">
          <el-input v-model="form.phone" placeholder="请输入联系电话" />
        </el-form-item>
        <el-form-item label="负责人">
          <el-select v-model="form.ownerId" filterable clearable placeholder="选择范围内负责人" style="width:100%"><el-option v-for="e in scopeInfo.owners||[]" :key="e.id" :value="e.id" :label="e.employee_no+' · '+e.name"/></el-select>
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
<el-drawer v-model="creditVisible" title="客户授信、账期与风险" size="95%" destroy-on-close><CreditBoard v-if="creditVisible"/></el-drawer>
</template>

<script setup>
import {dateTimeCell} from '@/utils/date-time'
import { ref, reactive, computed, watch, onMounted } from 'vue'
import BusinessHeader from '@/components/BusinessHeader.vue'
import request from '@/utils/request'
const scopeInfo=ref({})
import {useRouter,useRoute} from 'vue-router'
import CreditBoard from './CreditBoard.vue'
const creditVisible=ref(false)
import RemindersBoard from './RemindersBoard.vue'
const router=useRouter(),remindersVisible=ref(false)
const route=useRoute()
import BusinessTabs from '@/components/BusinessTabs.vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Search, Plus } from '@element-plus/icons-vue'
import { listCustomers, createCustomer, updateCustomer, deleteCustomer, customerToPool } from '@/api/business'

const keyword = ref('')
const level = ref('')
const industry = ref('')
const customers = ref([])
const loading = ref(false)
const page=ref(1),ownerFilter=ref('')
const owners=computed(()=>[...new Set(customers.value.map(c=>c.ownerName).filter(Boolean))])
const filteredCustomers=computed(()=>customers.value.filter(c=>(!keyword.value || [c.name,c.phone,c.contact].some(v=>v?.includes(keyword.value.trim()))) && (!level.value || c.level===level.value) && (!industry.value || c.industry===industry.value) && (!ownerFilter.value || c.ownerName===ownerFilter.value)))
const total=computed(()=>filteredCustomers.value.length)
const pagedCustomers=computed(()=>filteredCustomers.value.slice((page.value-1)*10,page.value*10))
const customerTabs=computed(()=>[{value:'',label:'全部客户',count:customers.value.length},...['A','B','C'].map(value=>({value,label:value+'级客户',count:customers.value.filter(c=>c.level===value).length}))])
watch([keyword,level,industry,ownerFilter],()=>{page.value=1})
function resetFilters(){keyword.value='';level.value='';industry.value='';ownerFilter.value='';page.value=1}

// 酒店/民宿行业分类
const industries = ref(['民宿运营', '民宿', '精品民宿', '民宿管理公司'])

const dialogVisible = ref(false)
const saving = ref(false)
const formRef = ref(null)
const form = reactive({ id: null, name: '', industry: '', level: '', contact: '', phone: '', ownerId:null, ownerName: '', remark: '' })
const rules = { name: [{ required: true, message: '请输入客户名称', trigger: 'blur' }] }

const load = async () => {
  loading.value = true
  try {
    const [res, industryRes] = await Promise.all([listCustomers({}),request.get('/customers/industries')])
    industries.value=industryRes.data||[]
    const data = res.data || []
    customers.value = data
    page.value=Math.min(page.value,Math.max(1,Math.ceil(total.value/10)))
  } finally {
    loading.value = false
  }
}

const openDialog = async (row) => {
  scopeInfo.value=(await request.get('/data-scope')).data
  if (row) {
    Object.assign(form, { id: row.id, name: row.name, industry: row.industry, level: row.level, contact: row.contact, phone: row.phone, ownerId:row.ownerId, ownerName: row.ownerName, remark: row.remark })
  } else {
    Object.assign(form, { id: null, name: '', industry: '', level: '', contact: '', phone: '', ownerId:null, ownerName: '', remark: '' })
  }
  dialogVisible.value = true
}

const save = () => {
  formRef.value.validate(async (valid) => {
    if (!valid) return
    saving.value = true
    try {
      const payload = { name: form.name, industry: form.industry, level: form.level, contact: form.contact, phone: form.phone, ownerId:form.ownerId, ownerName:form.ownerId?null:form.ownerName, remark: form.remark }
      if (form.id) {
        await updateCustomer(form.id, payload)
        ElMessage.success('客户已更新')
      } else {
        await createCustomer(payload)
        ElMessage.success('客户已创建')
      }
      dialogVisible.value = false
      load()
    } finally {
      saving.value = false
    }
  })
}

const toPool = async (row) => {
  const { value } = await ElMessageBox.prompt('请输入释放到公海的原因', '放公海', { inputValue: '跟进超期释放', confirmButtonText: '确定', cancelButtonText: '取消' })
  await customerToPool(row.id, value)
  ElMessage.success('已放入公海')
  load()
}

const remove = async (row) => {
  await ElMessageBox.confirm(`确定删除客户「${row.name}」吗？`, '提示', { type: 'warning' })
  await deleteCustomer(row.id)
  ElMessage.success('已删除')
  load()
}

const levelType = (l) => ({ A: 'danger', B: 'warning', C: 'info' }[l] || 'info')

async function openNew(){if(route.query.action!=='new' || !scopeInfo.value.canCreateCustomer)return;await openDialog();const query={...route.query};delete query.action;await router.replace({query})}
watch(()=>route.query.action,openNew)
onMounted(async()=>{scopeInfo.value=(await request.get('/data-scope')).data;await load();await openNew()})
</script>

<style scoped>
.toolbar { display: flex; gap: 12px; margin-bottom: 16px; }
.pager { margin-top: 16px; justify-content: flex-end; }
</style>
