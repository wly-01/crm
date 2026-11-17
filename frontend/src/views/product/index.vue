<template>
  <div class="page">
    <el-card shadow="never">
      <div class="toolbar">
        <el-input v-model="keyword" placeholder="搜索产品名称 / 编码" :prefix-icon="Search" clearable style="width: 240px" @keyup.enter="load" @clear="load" />
        <el-select v-model="category" placeholder="用品分类" clearable filterable style="width: 180px" @change="load">
          <el-option-group v-for="g in categoryGroups" :key="g.label" :label="g.label">
            <el-option v-for="c in g.options" :key="c.value" :label="c.label" :value="c.value" />
          </el-option-group>
        </el-select>
        <el-select v-model="statusFilter" placeholder="状态" clearable style="width: 120px" @change="load">
          <el-option label="在售" value="在售" />
          <el-option label="下架" value="下架" />
        </el-select>
        <el-button v-if="canManage" type="primary" :icon="Plus" @click="openDialog()">新增产品</el-button>
      </div>

      <el-table :data="pagedProducts" stripe v-loading="loading">
        <el-table-column prop="code" label="编码" width="120" />
        <el-table-column prop="name" label="产品名称" min-width="180" />
        <el-table-column prop="category" label="分类" width="120">
          <template #default="{ row }"><el-tag size="small" type="info">{{ row.category }}</el-tag></template>
        </el-table-column>
        <el-table-column prop="spec" label="规格" min-width="180" show-overflow-tooltip>
          <template #default="{ row }"><span class="spec-text">{{ row.spec || '—' }}</span></template>
        </el-table-column>
        <el-table-column prop="brand" label="品牌" width="120" show-overflow-tooltip>
          <template #default="{ row }">{{ row.brand || '—' }}</template>
        </el-table-column>
        <el-table-column prop="material" label="材质" width="120" show-overflow-tooltip>
          <template #default="{ row }">{{ row.material || '—' }}</template>
        </el-table-column>
        <el-table-column prop="color" label="颜色" width="90">
          <template #default="{ row }">{{ row.color || '—' }}</template>
        </el-table-column>
        <el-table-column prop="price" label="参考价" width="110" sortable>
          <template #default="{ row }"><span class="price">¥{{ row.price }}</span></template>
        </el-table-column>
        <el-table-column prop="unit" label="基本单位" width="100" />
        <el-table-column prop="status" label="状态" width="90">
          <template #default="{ row }">
            <el-tag :type="row.status === '在售' ? 'success' : 'info'" size="small">{{ row.status }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column v-if="canManage" label="操作" width="140" fixed="right">
          <template #default="{ row }">
            <el-button size="small" type="primary" link @click="openDialog(row)">编辑</el-button>
            <el-button size="small" type="danger" link @click="remove(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <el-pagination v-model:current-page="page" class="pager" background layout="total, prev, pager, next" :total="total" :page-size="10" />
    </el-card>

    <!-- 编辑/新增产品弹窗：三标签页 -->
    <el-dialog v-model="dialogVisible" :title="form.id ? '编辑产品' : '新增产品'" width="720px" :close-on-click-modal="false">
      <el-tabs v-model="activeTab">
        <!-- ============ 基本信息 ============ -->
        <el-tab-pane label="基本信息" name="basic">
          <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
            <el-row :gutter="12">
              <el-col :span="12">
                <el-form-item label="产品编码" prop="code">
                  <el-input v-model="form.code" placeholder="如：HC-T001" />
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="产品名称" prop="name">
                  <el-input v-model="form.name" placeholder="如：超细纤维洗车毛巾" />
                </el-form-item>
              </el-col>
            </el-row>
            <el-form-item label="所属分类" prop="category">
              <el-select v-model="form.category" placeholder="请选择分类" filterable style="width: 100%" @change="onCategoryChange">
                <el-option-group v-for="g in categoryGroups" :key="g.label" :label="g.label">
                  <el-option v-for="c in g.options" :key="c.value" :label="c.label" :value="c.value" />
                </el-option-group>
              </el-select>
            </el-form-item>
            <el-form-item label="规格摘要">
              <el-input v-model="form.spec" placeholder="如：40×60cm，蓝色，300g/㎡" />
            </el-form-item>
            <el-row :gutter="12">
              <el-col :span="8">
                <el-form-item label="品牌">
                  <el-input v-model="form.brand" placeholder="如：华辰" />
                </el-form-item>
              </el-col>
              <el-col :span="8">
                <el-form-item label="材质">
                  <el-input v-model="form.material" placeholder="如：超细纤维" />
                </el-form-item>
              </el-col>
              <el-col :span="8">
                <el-form-item label="颜色">
                  <el-input v-model="form.color" placeholder="如：蓝色" />
                </el-form-item>
              </el-col>
            </el-row>
            <el-row :gutter="12">
              <el-col :span="8">
                <el-form-item label="基本单位" prop="unit">
                  <el-select v-model="form.unit" placeholder="请选择单位" filterable allow-create style="width: 100%" :disabled="!!form.id">
                    <el-option v-for="u in units" :key="u" :label="u" :value="u" />
                  </el-select>
                </el-form-item>
              </el-col>
              <el-col :span="8">
                <el-form-item label="参考价(元)" prop="price">
                  <el-input-number v-model="form.price" :min="0" :precision="2" :step="0.1" style="width: 100%" />
                </el-form-item>
              </el-col>
              <el-col :span="8">
                <el-form-item label="来源">
                  <el-select v-model="form.source" placeholder="请选择" clearable style="width: 100%">
                    <el-option label="自有生产" value="自有生产" />
                    <el-option label="外采" value="外采" />
                    <el-option label="代工" value="代工" />
                  </el-select>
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
                    <el-radio value="在售">在售</el-radio>
                    <el-radio value="下架">下架</el-radio>
                  </el-radio-group>
                </el-form-item>
              </el-col>
            </el-row>
            <el-form-item label="产品说明">
              <el-input v-model="form.remark" type="textarea" :rows="3" maxlength="500" show-word-limit placeholder="演示商品，材质、规格、价格与包装数量待实际业务确认" />
            </el-form-item>
          </el-form>
        </el-tab-pane>

        <!-- ============ 差异属性 ============ -->
        <el-tab-pane label="差异属性" name="attrs">
          <el-form label-width="90px">
            <el-alert
              v-if="currentAttrs.length === 0"
              type="info" :closable="false" show-icon
              title="当前分类未配置属性模板，请先在「产品分类」中为该分类添加属性"
            />
            <el-form-item v-for="attr in currentAttrs" :key="attr.code" :label="attr.name" :required="attr.required">
              <el-input-number v-if="['number','integer'].includes(attr.type)" v-model="specForm[attr.code]" :precision="attr.type === 'integer' ? 0 : undefined" />
              <el-select v-else-if="attr.type === 'select'" v-model="specForm[attr.code]" filterable :allow-create="!attr.options?.length">
                <el-option v-for="option in (attr.options || [])" :key="option" :label="option" :value="option" />
              </el-select>
              <el-input v-else v-model="specForm[attr.code]" :placeholder="'请输入' + attr.name + (attr.unit ? '（' + attr.unit + '）' : '')" />
            </el-form-item>
          </el-form>
        </el-tab-pane>

        <!-- ============ 包装单位 ============ -->
        <el-tab-pane label="包装单位" name="packing">
          <div class="packing-block">
            <div class="packing-head">
              <span class="packing-tip">定义产品的多单位包装及换算关系（直接换算，不需层级）</span>
              <el-button size="small" type="primary" plain :icon="Plus" @click="addPacking">添加包装</el-button>
            </div>
            <el-table :data="form.packings" border size="small">
              <el-table-column label="包装单位" min-width="140">
                <template #default="{ row }">
                  <el-select v-model="row.unit" placeholder="单位" filterable allow-create style="width: 100%">
                    <el-option v-for="u in units" :key="u" :label="u" :value="u" />
                  </el-select>
                </template>
              </el-table-column>
              <el-table-column label="换算数量" min-width="140">
                <template #default="{ row }">
                  <el-input-number v-model="row.quantity" :min="0.001" :precision="3" :step="1" style="width: 100%" />
                </template>
              </el-table-column>
              <el-table-column label="条码" min-width="160">
                <template #default="{ row }">
                  <el-input v-model="row.barcode" placeholder="无条码留空" />
                </template>
              </el-table-column>
              <el-table-column label="状态" width="70" align="center">
                <template #default="{ row }">
                  <el-switch v-model="row.enabled" />
                </template>
              </el-table-column>
              <el-table-column label="操作" width="60" align="center">
                <template #default="{ $index }">
                  <el-button size="small" type="danger" link :icon="Delete" @click="removePacking($index)" />
                </template>
              </el-table-column>
            </el-table>
            <div class="packing-hint">换算数量 = 1 个该包装单位对应的基本单位（{{ form.unit || '—' }}）数量</div>
          </div>
        </el-tab-pane>
      </el-tabs>

      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="save">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, watch, onMounted } from 'vue'
import { useUserStore } from '@/store/user'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Search, Plus, Delete } from '@element-plus/icons-vue'
import { listProducts, createProduct, updateProduct, deleteProduct, listProductCategories, listProductUnits } from '@/api/business'

const userStore = useUserStore()
const canManage = computed(() => userStore.userInfo?.roleCodes?.some(code => ['ROLE_ADMIN', 'ROLE_PRODUCT_ADMIN'].includes(code)))

// 分类与单位从后端动态加载
const categories = ref([])
const units = ref([])

const categoryGroups = computed(() => categories.value.filter(c=>!c.parentCode).map(c=>({label:c.name,options:[{value:c.name,label:c.name},...categories.value.filter(x=>x.parentCode===c.code).map(x=>({value:x.name,label:x.name}))]})))
const currentAttrs = computed(() => categories.value.find(c=>c.name===form.category)?.attributes || [])

// 规格属性填写值（按属性编码存储）
const specForm = ref({})

const keyword = ref('')
const category = ref('')
const statusFilter = ref('')
const products = ref([])
const page = ref(1)
const pagedProducts = computed(() => products.value.slice((page.value - 1) * 10, page.value * 10))
const loading = ref(false)
const total = ref(0)

const dialogVisible = ref(false)
const saving = ref(false)
const activeTab = ref('basic')
const formRef = ref(null)
const form = reactive({
  id: null, name: '', category: '', code: '', price: 0, stock: undefined, unit: '', status: '在售',
  spec: '', brand: '', material: '', color: '', source: '', sortOrder: 1, remark: '',
  packings: []
})
const rules = {
  code: [{ required: true, message: '请输入产品编码', trigger: 'blur' }],
  name: [{ required: true, message: '请输入产品名称', trigger: 'blur' }],
  category: [{ required: true, message: '请选择所属分类', trigger: 'change' }],
  unit: [{ required: true, message: '请选择基本单位', trigger: 'change' }]
}

const loadOptions = async () => {
  try {
    const [c, u] = await Promise.all([listProductCategories(), listProductUnits()])
    categories.value = (c.data || []).filter(x => x.status === '启用')
    units.value = (u.data || []).filter(x => x.status === '启用').map(x => x.name)

  } catch (e) {}
}

const load = async () => {
  loading.value = true
  try {
    const res = await listProducts()
    let data = res.data || []
    const search = keyword.value.trim()
    if (search) data = data.filter(x => [x.name, x.code].some(value => value?.includes(search)))
    if (category.value) data = data.filter(x => x.category === category.value)
    if (statusFilter.value) data = data.filter((x) => x.status === statusFilter.value)
    products.value = data
    total.value = data.length
    page.value = Math.max(1, Math.min(page.value, Math.ceil(data.length / 10)))
  } finally {
    loading.value = false
  }
}

const openDialog = (row) => {
  specForm.value = {}
  activeTab.value = 'basic'
  if (row) {
    Object.assign(form, {
      id: row.id, name: row.name, category: row.category, code: row.code,
      price: Number(row.price), stock: row.stock ?? undefined, unit: row.unit, status: row.status,
      spec: row.spec || '', brand: row.brand || '', material: row.material || '', color: row.color || '',
      source: row.source || '', sortOrder: row.sortOrder ?? 1, remark: row.remark || '',
      packings: JSON.parse(JSON.stringify(row.packings || []))
    })
  } else {
    Object.assign(form, {
      id: null, name: '', category: categories.value[0]?.name || '', code: '', price: 0, stock: undefined,
      unit: units.value[0] || '', status: '在售', spec: '', brand: '', material: '', color: '',
      source: '', sortOrder: 1, remark: '', packings: []
    })
  }
  if (row) specForm.value = { ...(row.attributes || {}) }
  dialogVisible.value = true
}

// 分类 → 默认推荐单位映射（结合民宿产品分类）
const categoryUnitMap = {
  '一次性拖鞋': '双', '一次性牙刷': '支',
  // 床上用品
  '被子': '条', '床单': '张', '枕头': '个', '被套': '套', '枕套': '个',
  '床垫保护垫': '张', '毛毯': '条', '床垫': '张', '抱枕': '个',
  // 洗漱用品 / 毛巾浴巾
  '洗漱套装': '套', '洗护用品': '瓶',
  '毛巾': '条', '浴巾': '条', '浴袍': '件',
  // 餐饮用品
  '一次性杯具': '个', '茶叶咖啡': '盒', '餐具': '套', '电水壶': '个',
  // 清洁用品
  '擦拭布': '条', '洗车毛巾': '条', '清洁刷具': '个',
  // 衣架衣橱
  '衣架': '个', '晾衣架': '个', '收纳箱': '个', '熨烫用品': '个',
  // 客用易耗品
  '矿泉水': '瓶', '纸笔': '支', '雨伞': '把', '急救包': '包',
  // 消防安防
  '灭火器': '个', '烟感报警器': '个', '应急灯': '个', '急救箱': '个',
  // 软装装饰
  '窗帘': '米', '地毯': '张', '绿植': '盆', '香薰': '瓶', '灯具': '盏'
}

const onCategoryChange = () => {
  specForm.value = {}
  // 根据所选分类推荐默认单位（仅新增产品时自动带出，编辑时保留原单位）
  const recommended = categoryUnitMap[form.category]
  if (recommended && !form.id && units.value.includes(recommended)) {
    form.unit = recommended
  }
}

// 汇总规格属性为文本
const buildSpec = () => {
  const parts = currentAttrs.value
    .filter(a => specForm.value[a.code] !== undefined && specForm.value[a.code] !== null && specForm.value[a.code] !== '')
    .map(a => `${specForm.value[a.code]}${a.unit || ''}`)
  return parts.join('，')
}

// 填写规格属性时自动汇总到规格摘要
watch(specForm, () => {
  if (currentAttrs.value.length) {
    form.spec = buildSpec()
  }
}, { deep: true })

// 包装单位
const addPacking = () => {
  form.packings.push({ unit: '', quantity: 1, barcode: '', enabled: true })
}
const removePacking = (idx) => {
  form.packings.splice(idx, 1)
}

const save = () => {
  formRef.value.validate(async (valid) => {
    if (!valid) return
    saving.value = true
    try {
      if (!form.spec && currentAttrs.value.length) {
        form.spec = buildSpec()
      }
      // 产品基础信息、分类属性和包装一起保存。
      const payload = {
        name: form.name, category: form.category, code: form.code,
        price: form.price, stock: form.id ? undefined : form.stock, unit: form.unit, status: form.status,
        spec: form.spec || null, brand:form.brand, material:form.material, color:form.color, source:form.source, sortOrder:form.sortOrder, remark:form.remark, packings:form.packings, attributes:specForm.value
      }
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

onMounted(() => {
  load()
  loadOptions()
})
</script>

<style scoped>
.stock-unknown { color: var(--el-text-color-secondary); font-size: 13px; }
.stock-empty { color: var(--el-color-danger); }
.toolbar { display: flex; gap: 12px; margin-bottom: 16px; flex-wrap: wrap; }
.price { color: #f56c6c; font-weight: 600; }
.spec-text { color: #606266; font-size: 13px; }
.pager { margin-top: 16px; justify-content: flex-end; }

.packing-block { border: 1px solid #e4e7ed; border-radius: 6px; padding: 12px; }
.packing-head { display: flex; align-items: center; justify-content: space-between; margin-bottom: 10px; }
.packing-tip { font-size: 12px; color: #909399; }
.packing-hint { font-size: 12px; color: #909399; margin-top: 10px; }
</style>
