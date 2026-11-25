<template>
  <div class="page">
    <el-card shadow="never">
      <div class="toolbar">
        <el-input v-model="keyword" placeholder="搜索合同编号 / 客户" :prefix-icon="Search" clearable style="width: 240px" @keyup.enter="load" />
        <el-select v-model="status" placeholder="合同状态" clearable style="width: 140px" @change="load">
          <el-option label="待签署" value="待签署" />
          <el-option label="执行中" value="执行中" />
          <el-option label="已完成" value="已完成" />
          <el-option label="已终止" value="已终止" />
        </el-select>
        <el-button type="primary" :icon="Plus" @click="openDialog()">新建合同</el-button>
      </div>

      <el-table :data="pagedRows" stripe v-loading="loading">
        <el-table-column prop="no" label="合同编号" width="160" />
        <el-table-column prop="customer" label="客户" min-width="160" />
        <el-table-column prop="amount" label="合同金额" width="130">
          <template #default="{ row }"><span class="amount">¥{{ row.amount }}</span></template>
        </el-table-column>
        <el-table-column prop="status" label="状态" width="100">
          <template #default="{ row }"><el-tag :type="statusType(row.status)" size="small">{{ row.status }}</el-tag></template>
        </el-table-column>
        <el-table-column prop="approvalStatus" label="审批状态" min-width="170"/>
        <el-table-column prop="signDate" label="签署日期" width="130"  :formatter="dateCell"/>
        <el-table-column prop="owner" label="负责人" width="100" />
        <el-table-column label="操作" width="450" fixed="right">
          <template #default="{ row }">
            <el-tag v-if="row.approvalStatus==='审批中'" size="small" type="warning">审批中</el-tag><el-tag v-else-if="row.approvalStatus==='已通过'" size="small" type="success">已通过</el-tag><el-button v-else-if="!['已完成','已终止'].includes(row.status)" size="small" type="warning" link @click="submitApproval(row)">{{['已驳回','已撤回','待重新审批'].includes(row.approvalStatus)?'重新提交审批':'提交审批'}}</el-button><el-button size="small" type="primary" link @click="approvalContractId=row.id;approvalVisible=true">审批记录</el-button><el-button size="small" type="primary" link @click="openOrders(row.id)">关联订单</el-button><el-button size="small" type="primary" link @click="attachmentId=row.id;attachmentsVisible=true">附件</el-button><el-button size="small" type="primary" link @click="openDialog(row)">编辑</el-button>
            <el-button size="small" type="danger" link @click="remove(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <el-pagination v-model:current-page="currentPage" class="pager" background layout="total, prev, pager, next" :total="total" :page-size="10" />
    </el-card>

    <el-dialog v-model="dialogVisible" :title="form.id ? '编辑合同' : '新建合同'" width="520px">
      <el-alert title="新合同先保存为待签署；审批通过后登记签署日期并设为执行中。重要信息或合同附件变化后需重新审批。" type="info" :closable="false" style="margin-bottom:16px"/>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
        <el-form-item label="合同编号" prop="no">
          <el-input v-model="form.no" placeholder="请输入合同编号" />
        </el-form-item>
        <el-form-item label="客户">
          <el-select v-model="form.customerId" filterable placeholder="请选择客户" style="width: 100%" @change="onCustomerChange">
            <el-option v-for="c in customerOptions" :key="c.id" :label="c.name" :value="c.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="合同金额">
          <el-input-number v-model="form.amount" :min="0" :precision="2" style="width: 100%" />
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="form.status" placeholder="请选择状态" style="width: 100%">
            <el-option label="待签署" value="待签署" />
            <el-option label="执行中" value="执行中" />
            <el-option label="已完成" value="已完成" />
            <el-option label="已终止" value="已终止" />
          </el-select>
        </el-form-item>
        <el-form-item label="签署日期">
          <el-date-picker v-model="form.signDate" type="date" value-format="YYYY-MM-DD" placeholder="留空默认当天" style="width:100%"  format="YYYY-MM-DD"/>
        </el-form-item>
        <el-form-item label="负责人">
          <el-input v-model="form.ownerName" placeholder="请输入负责人姓名" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="save">保存</el-button>
      </template>
    </el-dialog>
  </div>
<el-drawer v-model="approvalVisible" title="合同审批记录" size="95%" destroy-on-close @closed="load"><ContractApprovals v-if="approvalVisible" :contract-id="approvalContractId"/></el-drawer>
<el-drawer v-model="ordersVisible" title="合同关联订单与执行情况" size="90%" destroy-on-close>
  <div v-loading="ordersLoading"><el-alert v-if="ordersError" :title="ordersError" type="error" :closable="false"/><template v-if="contractOrders">
    <h2>{{contractOrders.contract.no}} <el-tag>{{contractOrders.contract.status}}</el-tag></h2>
    <el-alert title="仅统计当前权限可见的关联订单。金额单位：元；金额汇总仅含已确认订单，草稿与取消订单不计入；未关联到订单的历史合同累计回款不重复相加。" type="info" :closable="false"/>
    <div class="contract-summary"><div v-for="item in contractStats" :key="item.key"><span>{{item.label}}</span><strong>{{item.money?'¥'+money(contractOrders.summary[item.key]):contractOrders.summary[item.key]}}</strong></div></div>
    <el-table :data="contractOrders.orders" stripe empty-text="此范围暂无关联订单"><el-table-column label="订单编号" min-width="220"><template #default="{row}"><el-button link type="primary" @click="router.push({path:'/order/sales',query:{orderId:row.id,tab:'contract'}})">{{row.order_no}}</el-button></template></el-table-column><el-table-column prop="customer_name" label="客户" min-width="190"/><el-table-column prop="status" label="状态" width="100"/><el-table-column prop="fulfillment_status" label="履约状态" width="110"/><el-table-column v-for="c in [['payable_amount','订单金额'],['net_amount','净销售额'],['received_amount','实际回款'],['refunded_amount','实际退款'],['outstanding_amount','当前未收']]" :key="c[0]" :label="c[1]" width="130"><template #default="{row}">¥{{money(row[c[0]])}}</template></el-table-column></el-table>
  </template></div>
</el-drawer>
<el-drawer v-model="attachmentsVisible" title="合同扫描件与业务附件" size="95%" destroy-on-close><BusinessAttachments v-if="attachmentsVisible" target-type="CONTRACT" :target-id="attachmentId"/></el-drawer>
</template>

<script setup>
import {dateCell} from '@/utils/date-time'
import { useListPage } from '@/utils/use-list-page'
import { ref, reactive, onMounted, watch } from 'vue'
import {useRouter,useRoute} from 'vue-router'
import request from '@/utils/request'
import {getUser} from '@/utils/auth'
import {hasPermission} from '@/utils/permission'
import BusinessAttachments from '@/components/BusinessAttachments.vue'
import ContractApprovals from '../approval/ContractApprovals.vue'
const approvalVisible=ref(false),approvalContractId=ref()
async function submitApproval(row){let reason;try{({value:reason}=await ElMessageBox.prompt('核对合同金额、客户及附件后，填写提交原因。新合同审批通过并签署后才能执行。','提交合同审批',{inputType:'textarea',inputValidator:v=>!!v?.trim()&&v.length<=500||'请填写500字以内原因'}))}catch{return}await request.post('/contracts/'+row.id+'/approval',{reason});ElMessage.success('合同审批已提交');await load();approvalContractId.value=row.id;approvalVisible.value=true}
const attachmentsVisible=ref(false),attachmentId=ref()
const router=useRouter(),route=useRoute(),ordersVisible=ref(false),ordersLoading=ref(false),ordersError=ref(''),contractOrders=ref(null)
const money=v=>Number(v||0).toLocaleString('zh-CN',{minimumFractionDigits:2,maximumFractionDigits:2})
const contractStats=[{key:'orderCount',label:'可见关联订单'},{key:'confirmedCount',label:'已确认订单'},{key:'net_amount',label:'当前净销售额',money:true},{key:'received_amount',label:'实际回款',money:true},{key:'refunded_amount',label:'实际退款',money:true},{key:'outstanding_amount',label:'当前未收',money:true}]
let orderSequence=0
async function openOrders(id){
  const seq=++orderSequence;ordersVisible.value=true;ordersLoading.value=true;ordersError.value='';contractOrders.value=null
  try{const r=await request.get('/contracts/'+id+'/orders');if(seq===orderSequence)contractOrders.value=r.data}
  catch{if(seq===orderSequence)ordersError.value='关联订单加载失败，请检查权限后重试'}
  finally{if(seq===orderSequence)ordersLoading.value=false}
}
function openContractQuery(){const id=String(route.query.contractId||'');if(/^[1-9][0-9]*$/.test(id))openOrders(id)}
watch(()=>route.query.contractId,openContractQuery)
import { ElMessage, ElMessageBox } from 'element-plus'
import { Search, Plus } from '@element-plus/icons-vue'
import { listContracts, createContract, updateContract, deleteContract } from '@/api/business'
import { listCustomers } from '@/api/business'

const today=()=>{const d=new Date();return `${d.getFullYear()}-${String(d.getMonth()+1).padStart(2,'0')}-${String(d.getDate()).padStart(2,'0')}`}
const keyword = ref('')
const status = ref('')
const contracts = ref([])
const customerOptions = ref([])
const loading = ref(false)
const total = ref(0)

const dialogVisible = ref(false)
const saving = ref(false)
const formRef = ref(null)
const form = reactive({ id: null, no: '', customerId: null, customerName: '', amount: 0, status: '待签署', signDate: '', ownerName: '' })
const rules = { no: [{ required: true, message: '请输入合同编号', trigger: 'blur' }] }

const load = async () => {
  loading.value = true
  try {
    const res = await listContracts({ keyword: keyword.value, status: status.value })
    const data = res.data || []
    contracts.value = data
    total.value = data.length
  } finally {
    loading.value = false
  }
}

const loadCustomers = async () => {
  if(!hasPermission(getUser(),'customer'))return
  const res = await listCustomers({})
  customerOptions.value = res.data || []
}

const onCustomerChange = (val) => {
  const c = customerOptions.value.find((x) => x.id === val)
  form.customerName = c ? c.name : ''
}

const openDialog = (row) => {
  if (row) {
    Object.assign(form, { id: row.id, no: row.no, customerId: row.customerId, customerName: row.customer, amount: Number(row.amount), status: row.status, signDate: row.signDate, ownerName: row.owner })
  } else {
    Object.assign(form, { id: null, no: '', customerId: null, customerName: '', amount: 0, status: '待签署', signDate: today(), ownerName: getUser()?.name || '' })
  }
  dialogVisible.value = true
}

const save = () => {
  formRef.value.validate(async (valid) => {
    if (!valid) return
    saving.value = true
    try {
      const payload = { no: form.no, customerId: form.customerId, customerName: form.customerName, amount: form.amount, status: form.status, signDate: form.signDate, ownerName: form.ownerName }
      if (form.id) {
        await updateContract(form.id, payload)
        ElMessage.success('合同已更新')
      } else {
        await createContract(payload)
        ElMessage.success('合同已创建')
      }
      dialogVisible.value = false
      load()
    } finally {
      saving.value = false
    }
  })
}

const remove = async (row) => {
  await ElMessageBox.confirm(`确定删除合同「${row.no}」吗？`, '提示', { type: 'warning' })
  await deleteContract(row.id)
  ElMessage.success('已删除')
  load()
}

const statusType = (s) => ({ 待签署: 'warning', 执行中: 'primary', 已完成: 'success', 已终止: 'info' }[s] || 'info')

onMounted(() => { load(); loadCustomers(); openContractQuery() })
const { currentPage, pagedRows } = useListPage(contracts, [keyword, status])
</script>

<style scoped>
.contract-summary{display:grid;grid-template-columns:repeat(auto-fit,minmax(150px,1fr));gap:14px;margin:20px 0}.contract-summary>div{background:#f5f7fa;padding:16px;border-radius:8px}.contract-summary span{display:block;color:#8a96a8;font-size:13px}.contract-summary strong{display:block;font-size:22px;margin-top:12px}
.toolbar { display: flex; gap: 12px; margin-bottom: 16px; }
.amount { color: #f56c6c; font-weight: 600; }
.pager { margin-top: 16px; justify-content: flex-end; }
</style>
