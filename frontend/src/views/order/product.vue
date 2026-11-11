<template>
  <div class="page">
    <el-card shadow="never">
      <div class="toolbar">
        <el-input v-model="keyword" placeholder="搜索产品名称" :prefix-icon="Search" clearable style="width: 240px" @keyup.enter="load" />
        <el-select v-model="category" placeholder="产品分类" clearable style="width: 150px" @change="load">
          <el-option label="软件产品" value="软件产品" />
          <el-option label="硬件产品" value="硬件产品" />
          <el-option label="服务" value="服务" />
        </el-select>
        <el-button type="primary" :icon="Plus" @click="openDialog()">新增产品</el-button>
      </div>

      <el-table :data="products" stripe v-loading="loading">
        <el-table-column prop="name" label="产品名称" min-width="180" />
        <el-table-column prop="category" label="分类" width="120">
          <template #default="{ row }"><el-tag size="small">{{ row.category }}</el-tag></template>
        </el-table-column>
        <el-table-column prop="code" label="产品编码" width="140" />
        <el-table-column prop="price" label="单价" width="120">
          <template #default="{ row }"><span class="price">¥{{ row.price }}</span></template>
        </el-table-column>
        <el-table-column prop="unit" label="单位" width="80" />
        <el-table-column prop="status" label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="row.status === '在售' ? 'success' : 'info'" size="small">{{ row.status }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="160" fixed="right">
          <template #default="{ row }">
            <el-button size="small" type="primary" link @click="openDialog(row)">编辑</el-button>
            <el-button size="small" type="danger" link @click="remove(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <el-pagination class="pager" background layout="total, prev, pager, next" :total="total" :page-size="10" />
    </el-card>

    <el-dialog v-model="dialogVisible" :title="form.id ? '编辑产品' : '新增产品'" width="520px">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
        <el-form-item label="产品名称" prop="name">
          <el-input v-model="form.name" placeholder="请输入产品名称" />
        </el-form-item>
        <el-form-item label="分类">
          <el-select v-model="form.category" placeholder="请选择分类" style="width: 100%">
            <el-option label="软件产品" value="软件产品" />
            <el-option label="硬件产品" value="硬件产品" />
            <el-option label="服务" value="服务" />
          </el-select>
        </el-form-item>
        <el-form-item label="产品编码">
          <el-input v-model="form.code" placeholder="请输入产品编码" />
        </el-form-item>
        <el-form-item label="单价">
          <el-input-number v-model="form.price" :min="0" :precision="2" style="width: 100%" />
        </el-form-item>
        <el-form-item label="单位">
          <el-input v-model="form.unit" placeholder="如 套、台、人天" />
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="form.status" placeholder="请选择状态" style="width: 100%">
            <el-option label="在售" value="在售" />
            <el-option label="下架" value="下架" />
          </el-select>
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
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Search, Plus } from '@element-plus/icons-vue'
import { listProducts, createProduct, updateProduct, deleteProduct } from '@/api/business'

const keyword = ref('')
const category = ref('')
const products = ref([])
const loading = ref(false)
const total = ref(0)

const dialogVisible = ref(false)
const saving = ref(false)
const formRef = ref(null)
const form = reactive({ id: null, name: '', category: '软件产品', code: '', price: 0, unit: '', status: '在售' })
const rules = { name: [{ required: true, message: '请输入产品名称', trigger: 'blur' }] }

const load = async () => {
  loading.value = true
  try {
    const res = await listProducts({ keyword: keyword.value, category: category.value })
    const data = res.data || []
    products.value = data
    total.value = data.length
  } finally {
    loading.value = false
  }
}

const openDialog = (row) => {
  if (row) {
    Object.assign(form, { id: row.id, name: row.name, category: row.category, code: row.code, price: Number(row.price), unit: row.unit, status: row.status })
  } else {
    Object.assign(form, { id: null, name: '', category: '软件产品', code: '', price: 0, unit: '', status: '在售' })
  }
  dialogVisible.value = true
}

const save = () => {
  formRef.value.validate(async (valid) => {
    if (!valid) return
    saving.value = true
    try {
      const payload = { name: form.name, category: form.category, code: form.code, price: form.price, unit: form.unit, status: form.status }
      if (form.id) {
        await updateProduct(form.id, payload)
        ElMessage.success('产品已更新')
      } else {
        await createProduct(payload)
        ElMessage.success('产品已创建')
      }
      dialogVisible.value = false
      load()
    } finally {
      saving.value = false
    }
  })
}

const remove = async (row) => {
  await ElMessageBox.confirm(`确定删除产品「${row.name}」吗？`, '提示', { type: 'warning' })
  await deleteProduct(row.id)
  ElMessage.success('已删除')
  load()
}

onMounted(load)
</script>

<style scoped>
.toolbar { display: flex; gap: 12px; margin-bottom: 16px; }
.price { color: #f56c6c; font-weight: 600; }
.pager { margin-top: 16px; justify-content: flex-end; }
</style>
