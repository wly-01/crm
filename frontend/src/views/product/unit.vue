<template>
  <div class="page">
    <el-card shadow="never">
      <div class="toolbar">
        <el-input v-model="keyword" placeholder="搜索单位名称 / 编码" :prefix-icon="Search" clearable style="width: 240px" @keyup.enter="load" />
        <el-button v-if="canManage" type="primary" :icon="Plus" @click="openDialog()">新增单位</el-button>
      </div>

      <el-table :data="filtered" stripe v-loading="loading">
        <el-table-column prop="sortOrder" label="排序" width="80" />
        <el-table-column prop="name" label="单位名称" min-width="140" />
        <el-table-column prop="code" label="单位编码" width="160" />
        <el-table-column prop="status" label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="row.status === '启用' ? 'success' : 'info'" size="small">{{ row.status }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="remark" label="备注" min-width="160" show-overflow-tooltip />
        <el-table-column v-if="canManage" label="操作" width="140" fixed="right">
          <template #default="{ row }">
            <el-button size="small" type="primary" link @click="openDialog(row)">编辑</el-button>
            <el-button size="small" type="danger" link @click="remove(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <el-dialog v-model="dialogVisible" :title="form.id ? '编辑单位' : '新增单位'" width="480px">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
        <el-form-item label="单位名称" prop="name">
          <el-input v-model="form.name" placeholder="如：双、支、套、条" />
        </el-form-item>
        <el-form-item label="单位编码">
          <el-input v-model="form.code" placeholder="如：PAIR、PIECE、SET" />
        </el-form-item>
        <el-form-item label="排序">
          <el-input-number v-model="form.sortOrder" :min="1" :precision="0" style="width: 100%" />
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="form.status" style="width: 100%">
            <el-option label="启用" value="启用" />
            <el-option label="停用" value="停用" />
          </el-select>
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="form.remark" type="textarea" :rows="2" placeholder="选填" />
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
import { ref, reactive, computed, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Search, Plus } from '@element-plus/icons-vue'
import { useUserStore } from '@/store/user'
import { listProductUnits, createProductUnit, updateProductUnit, deleteProductUnit } from '@/api/business'

const userStore = useUserStore()
const canManage = computed(() => userStore.userInfo?.roleCodes?.some(code => ['ROLE_ADMIN', 'ROLE_PRODUCT_ADMIN'].includes(code)))

const keyword = ref('')
const list = ref([])
const loading = ref(false)
const dialogVisible = ref(false)
const saving = ref(false)
const formRef = ref(null)
const form = reactive({ id: null, name: '', code: '', sortOrder: 0, status: '启用', remark: '' })
const rules = { name: [{ required: true, message: '请输入单位名称', trigger: 'blur' }] }

const filtered = computed(() => {
  if (!keyword.value.trim()) return list.value
  const kw = keyword.value.trim()
  return list.value.filter(u => (u.name && u.name.includes(kw)) || (u.code && u.code.includes(kw)))
})

const load = async () => {
  loading.value = true
  try {
    const res = await listProductUnits()
    list.value = res.data || []
  } finally {
    loading.value = false
  }
}

const openDialog = (row) => {
  if (row) {
    Object.assign(form, { id: row.id, name: row.name, code: row.code || '', sortOrder: row.sortOrder ?? 0, status: row.status, remark: row.remark || '' })
  } else {
    Object.assign(form, { id: null, name: '', code: '', sortOrder: Math.max(0, ...list.value.map(item => item.sortOrder || 0)) + 1, status: '启用', remark: '' })
  }
  dialogVisible.value = true
}

const save = () => {
  formRef.value.validate(async (valid) => {
    if (!valid) return
    saving.value = true
    try {
      const payload = { name: form.name, code: form.code || null, sortOrder: form.sortOrder, status: form.status, remark: form.remark || null }
      if (form.id) {
        await updateProductUnit(form.id, payload)
        ElMessage.success('单位已更新')
      } else {
        await createProductUnit(payload)
        ElMessage.success('单位已创建')
      }
      dialogVisible.value = false
      await load()
    } finally {
      saving.value = false
    }
  })
}

const remove = async (row) => {
  await ElMessageBox.confirm(`确定删除单位「${row.name}」吗？`, '提示', { type: 'warning' })
  await deleteProductUnit(row.id)
  ElMessage.success('已删除')
  load()
}

onMounted(load)
</script>

<style scoped>
.toolbar { display: flex; gap: 12px; margin-bottom: 16px; flex-wrap: wrap; }
</style>
