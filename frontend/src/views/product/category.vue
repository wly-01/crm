<template>
  <div class="page">
    <el-card shadow="never">
      <div class="toolbar">
        <el-input v-model="keyword" placeholder="搜索分类名称 / 编码" :prefix-icon="Search" clearable style="width: 240px" />
        <div class="toolbar-right">
          <el-button v-if="canManage && hasLocalCategories" :loading="saving" @click="importLocal">导入原本地分类</el-button>
          <el-button v-if="canManage" :icon="Refresh" @click="load">刷新</el-button>
          <el-button v-if="canManage" type="primary" :icon="Plus" @click="openDialog()">新增分类</el-button>
        </div>
      </div>

      <el-table :data="treeRows" row-key="rowKey" v-loading="loading" stripe
        :tree-props="{ children: 'children' }" default-expand-all>
        <el-table-column label="分类名称" min-width="200">
          <template #default="{ row }">
            <span :class="{ 'level-1': row.level === 1, 'level-2': row.level === 2 }">
              {{ row.name }}
            </span>
          </template>
        </el-table-column>
        <el-table-column prop="code" label="分类编码" width="160" />
        <el-table-column label="属性模板" width="130" align="center">
          <template #default="{ row }">
            <el-tag v-if="attrCount(row) > 0" type="success" size="small" effect="plain">{{ attrCount(row) }} 个属性</el-tag>
            <span v-else class="muted">无</span>
          </template>
        </el-table-column>
        <el-table-column prop="sortOrder" label="排序" width="70" align="center" />
        <el-table-column label="状态" width="90">
          <template #default="{ row }">
            <el-tag :type="row.status === '启用' ? 'success' : 'info'" size="small">{{ row.status }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="remark" label="说明" min-width="140" show-overflow-tooltip />
        <el-table-column v-if="canManage" label="操作" width="190" fixed="right">
          <template #default="{ row }">
            <el-button v-if="row.level === 1" size="small" type="primary" link @click="openDialog(null, row)">＋下级</el-button>
            <el-button size="small" type="primary" link @click="openDialog(row)">编辑</el-button>
            <el-button size="small" type="danger" link @click="remove(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <!-- 新增/编辑分类弹窗 -->
    <el-dialog v-model="dialogVisible" :title="dialogTitle" width="620px" :close-on-click-modal="false">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
        <el-form-item label="上级分类">
          <el-select v-model="form.parentCode" placeholder="不选则为顶级分类" clearable style="width: 100%">
            <el-option v-for="c in allTopCategories" :key="c.code" :label="c.name" :value="c.code" />
          </el-select>
        </el-form-item>
        <el-row :gutter="12">
          <el-col :span="12">
            <el-form-item label="分类名称" prop="name">
              <el-input v-model="form.name" placeholder="请输入分类名称" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="分类编码" prop="code">
              <el-input v-model="form.code" placeholder="如：CLEAN-CLOTH" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="12">
          <el-col :span="12">
            <el-form-item label="排序">
              <el-input-number v-model="form.sortOrder" :min="0" :precision="0" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="状态">
              <el-radio-group v-model="form.status">
                <el-radio value="启用">启用</el-radio>
                <el-radio value="停用">停用</el-radio>
              </el-radio-group>
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item label="分类说明">
          <el-input v-model="form.remark" type="textarea" :rows="2" maxlength="500" show-word-limit placeholder="选填" />
        </el-form-item>

        <!-- 属性模板 -->
        <el-form-item label="属性模板">
          <div class="attr-block">
            <div class="attr-block-head">
              <span class="attr-tip">定义该分类产品的差异属性，产品录入时按此模板填写</span>
              <el-button size="small" type="primary" plain :icon="Plus" @click="addAttr">添加属性</el-button>
            </div>
            <div v-if="form.attributes.length === 0" class="attr-empty">暂无属性，可点击「添加属性」定义</div>
            <div v-else class="attr-list">
              <div v-for="(attr, idx) in form.attributes" :key="idx" class="attr-row">
                <el-input v-model="attr.code" placeholder="属性编码" class="attr-code" />
                <el-input v-model="attr.name" placeholder="属性名称" class="attr-name" />
                <el-select v-model="attr.type" placeholder="类型" class="attr-type">
                  <el-option label="文本" value="text" />
                  <el-option label="数字" value="number" />
                  <el-option label="整数" value="integer" />
                  <el-option label="单选" value="select" />
                </el-select>
                <el-input v-if="attr.type === 'select'" :model-value="(attr.options || []).join(',')" @update:model-value="attr.options = $event.split(',').map(x => x.trim()).filter(Boolean)" placeholder="选项用逗号分隔" />
                <el-input v-model="attr.unit" placeholder="单位" class="attr-unit" />
                <el-checkbox v-model="attr.required">必填</el-checkbox>
                <el-button size="small" type="danger" link :icon="Delete" @click="removeAttr(idx)" />
              </div>
            </div>
          </div>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="save">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Search, Plus, Refresh, Delete } from '@element-plus/icons-vue'
import { useUserStore } from '@/store/user'
import { listProductCategories, createProductCategory, updateProductCategory, deleteProductCategory } from '@/api/business'

const userStore = useUserStore()
const canManage = computed(() => userStore.userInfo?.roleCodes?.some(code => ['ROLE_ADMIN', 'ROLE_PRODUCT_ADMIN'].includes(code)))

// ============ 状态 ============
const hasLocalCategories=ref(!!localStorage.getItem('crm_cat_meta_v3'))
const importLocal=async()=>{
  await ElMessageBox.confirm('将当前浏览器原有分类与属性模板导入数据库，已有分类保留原配置。','导入本地分类')
  saving.value=true
  try {
    const meta=JSON.parse(localStorage.getItem('crm_cat_meta_v3') || '{}')
    const existing=(await listProductCategories()).data || []
    const add=async(c,parentCode=null)=>{
      const old=existing.find(x=>x.code===c.code)
      if(old) {
        if(!(old.attributes || []).length && meta.attributes?.[c.code]?.length)
          await updateProductCategory(old.id,{...old,attributes:meta.attributes[c.code]})
      } else {
        const res=await createProductCategory({...c,parentCode,attributes:meta.attributes?.[c.code] || []})
        existing.push(res.data)
      }
    }
    for(const c of meta.customTops || []) await add(c)
    for(const c of [...existing]) await add(c,c.parentCode)
    for(const [parent,children] of Object.entries(meta.children || {})) {
      if(!existing.some(x=>x.code===parent)) continue
      for(const c of children) await add(c,parent)
    }
    hasLocalCategories.value=false
    ElMessage.success('本地分类已导入，后续修改保存到数据库');await load()
  } finally {saving.value=false}
}
const keyword = ref('')
const topCategories = ref([])   // 一级分类（来自后端）
const loading = ref(false)

const dialogVisible = ref(false)
const saving = ref(false)
const formRef = ref(null)
const form = reactive({ id: null, name: '', code: '', parentCode: '', sortOrder: 0, status: '启用', remark: '', attributes: [], isCustom: false })
const rules = {
  name: [{ required: true, message: '请输入分类名称', trigger: 'blur' }],
  code: [{ required: true, message: '请输入分类编码', trigger: 'blur' }]
}

// ============ 树形行数据 ============
const allTopCategories = computed(() => topCategories.value.filter(c => !c.parentCode && c.id !== form.id))
const treeRows = computed(() => {
  const kw=keyword.value.trim()
  const match=c=>!kw || c.name.includes(kw) || (c.code || '').includes(kw)
  return topCategories.value.filter(c=>!c.parentCode).map(c=>({ ...c, rowKey:c.id,level:1,
    children:topCategories.value.filter(x=>x.parentCode===c.code).map(x=>({...x,rowKey:x.id,level:2}))
  })).filter(c=>match(c) || c.children.some(match))
})
const attrCount = row => (row.attributes || []).length

// ============ 加载一级分类 ============
const load = async () => {
  loading.value = true
  try {
    const res = await listProductCategories()
    topCategories.value = res.data || []
  } finally {
    loading.value = false
  }
}

// ============ 弹窗 ============
const dialogTitle = computed(() => {
  if (form.id) return '编辑分类'
  if (form.parentCode) return '新增下级分类'
  return '新增分类'
})

const openDialog = (row, parentRow) => {
  Object.assign(form, row ? { ...row, parentCode:row.parentCode || '', attributes:JSON.parse(JSON.stringify(row.attributes || [])) }
    : { id:null,name:'',code:'',parentCode:parentRow?.code || '',sortOrder:0,status:'启用',remark:'',attributes:[] })
  dialogVisible.value=true
}

const addAttr = () => {
  form.attributes.push({ code: '', name: '', type: 'text', unit: '', required: false })
}
const removeAttr = (idx) => {
  form.attributes.splice(idx, 1)
}

const save = async () => {
  if(!await formRef.value.validate()) return
  saving.value=true
  try {
    const payload={name:form.name,code:form.code,parentCode:form.parentCode || null,sortOrder:form.sortOrder,status:form.status,remark:form.remark,attributes:form.attributes}
    if(form.id) await updateProductCategory(form.id,payload)
    else await createProductCategory(payload)
    ElMessage.success('分类已保存');dialogVisible.value=false;await load()
  } finally {saving.value=false}
}
const remove = async row => {
  await ElMessageBox.confirm(`确定删除分类「${row.name}」吗？`,'提示',{type:'warning'})
  await deleteProductCategory(row.id);ElMessage.success('已删除');await load()
}

onMounted(load)
</script>

<style scoped>
.toolbar { display: flex; gap: 12px; margin-bottom: 16px; flex-wrap: wrap; align-items: center; }
.toolbar-right { margin-left: auto; display: flex; gap: 12px; }
.level-1 { font-weight: 600; color: #303133; }
.level-2 { color: #606266; }
.muted { color: #c0c4cc; }

.attr-block { border: 1px solid #e4e7ed; border-radius: 6px; padding: 12px; width: 100%; }
.attr-block-head { display: flex; align-items: center; justify-content: space-between; margin-bottom: 10px; }
.attr-tip { font-size: 12px; color: #909399; }
.attr-empty { text-align: center; color: #c0c4cc; font-size: 13px; padding: 16px 0; }
.attr-list { display: flex; flex-direction: column; gap: 8px; }
.attr-row { display: flex; align-items: center; gap: 8px; }
.attr-code { width: 130px; }
.attr-name { width: 150px; }
.attr-type { width: 100px; }
.attr-unit { width: 90px; }
</style>
