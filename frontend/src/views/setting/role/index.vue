<template>
  <div class="page">
    <el-card shadow="never">
      <div class="toolbar">
        <el-input v-model="keyword" placeholder="搜索角色名称" :prefix-icon="Search" clearable style="width: 240px" />
        <el-button type="primary" :icon="Plus" @click="openDialog()">新增角色</el-button>
        <el-button v-if="canSort" :disabled="loading" @click="openSort">调整顺序</el-button>
      </div>

      <el-table v-loading="loading" :data="pagedRows" stripe>
        <el-table-column prop="name" label="角色名称" width="140" />
        <el-table-column prop="code" label="角色编码" width="170" />
        <el-table-column prop="memberCount" label="成员数" width="90" />
        <el-table-column prop="desc" label="描述" min-width="200" />
        <el-table-column prop="status" label="状态" width="90">
          <template #default="{ row }">
            <el-tag :type="row.status === '启用' ? 'success' : 'info'" size="small">{{ row.status }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="200" fixed="right">
          <template #default="{ row }">
            <div class="role-actions">
            <el-button size="small" type="primary" link @click="openDialog(row)">编辑</el-button>
            <el-button size="small" type="warning" link @click="openPermission(row)">权限设置</el-button>
            <el-button v-if="row.code !== 'ROLE_ADMIN'" size="small" type="primary" link @click="openTransfer(row)">迁移人员</el-button>
            <el-button v-if="row.code !== 'ROLE_ADMIN'" size="small" type="danger" link @click="handleDelete(row)">删除</el-button>
            </div>
          </template>
        </el-table-column>
      </el-table>

      <el-pagination v-model:current-page="currentPage" class="pager" background layout="total, prev, pager, next" :total="filteredRoles.length" :page-size="10" />
    </el-card>

    <el-dialog v-model="sortVisible" title="调整角色展示顺序" width="560px" :close-on-click-modal="!sortSaving" :show-close="!sortSaving">
      <p>拖动左侧手柄调整顺序，也可点击上移、下移。保存后同步到角色选择列表，不改变权限或审批顺序。</p>
      <div v-for="(role,index) in sortRows" :key="role.id" style="display:flex;align-items:center;gap:12px;padding:12px;border-bottom:1px solid var(--el-border-color-lighter)" @dragover.prevent @drop.prevent="dropRole(index)">
        <span :draggable="!sortSaving" style="cursor:grab;padding:4px" @dragstart="dragIndex=index" @dragend="dragIndex=null" aria-label="拖动调整顺序">☰</span>
        <span style="flex:1">{{role.name}}</span>
        <el-button link :disabled="index===0 || sortSaving" @click="moveRole(index,index-1)">上移</el-button>
        <el-button link :disabled="index===sortRows.length-1 || sortSaving" @click="moveRole(index,index+1)">下移</el-button>
      </div>
      <template #footer><el-button :disabled="sortSaving" @click="sortVisible=false">取消</el-button><el-button type="primary" :loading="sortSaving" @click="saveSort">保存顺序</el-button></template>
    </el-dialog>
    <!-- 新增/编辑角色弹窗 -->
    <el-dialog v-model="dialogVisible" :title="isEdit ? '编辑角色' : '新增角色'" width="620px" top="5vh">
      <el-form :model="form" label-width="90px">
        <div class="section-title">基础信息</div>
        <el-form-item label="角色名称" required>
          <el-input v-model="form.name" placeholder="请输入" />
        </el-form-item>
        <el-form-item label="角色编码">
          <el-input v-model="form.code" placeholder="留空自动生成" :disabled="isEdit" />
        </el-form-item>
        <el-form-item label="角色状态">
          <el-switch v-model="form.status" :active-value="1" :inactive-value="0" active-text="启用" inactive-text="停用" />
        </el-form-item>
        <el-form-item label="描述">
          <el-input v-model="form.desc" type="textarea" :rows="2" placeholder="请输入" />
        </el-form-item>

        <div class="section-title">权限设置</div>
        <el-form-item label="角色权限">
          <div class="perm-select">
            <el-tree
              ref="rolePermTreeRef"
              :data="permissionTree"
              show-checkbox
              node-key="id"
              :props="{ label: 'name', children: 'children' }"
              default-expand-all
            />
          </div>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">返回</el-button>
        <el-button type="primary" :loading="submitting" @click="submitForm">提交</el-button>
      </template>
    </el-dialog>

    <!-- 权限设置弹窗 -->
    <el-dialog v-model="permissionVisible" :title="`权限设置 - ${currentRole?.name || ''}`" width="560px" top="5vh">
      <div class="section-title">权限信息</div>
      <el-tree
        ref="permTreeRef"
        :data="permissionTree"
        show-checkbox
        node-key="id"
        :props="{ label: 'name', children: 'children' }"
        default-expand-all
      />
      <template #footer>
        <el-button @click="permissionVisible = false">返回</el-button>
        <el-button type="primary" :loading="submitting" @click="savePermission">提交</el-button>
      </template>
    </el-dialog>
    <el-dialog v-model="transferVisible" title="迁移角色人员" width="480px">
      <p>勾选「{{ transferSource?.name }}」中需要转出的人员，保留未选人员及其他角色。</p>
      <el-table :data="transferMembers" @selection-change="selectMembers">
        <el-table-column type="selection" width="45" />
        <el-table-column prop="employeeNo" label="员工编码" />
        <el-table-column prop="name" label="姓名" />
      </el-table>
      <el-select v-model="targetRoleId" placeholder="选择目标角色" style="width:100%;margin:16px 0">
        <el-option v-for="r in roles.filter(r => r.id !== transferSource?.id && r.status === '启用')" :key="r.id" :value="r.id" :label="r.name" />
      </el-select>
      <el-checkbox v-model="deleteSource" :disabled="!transferMembers.length || selectedMembers.length!==transferMembers.length">全部人员转出后可删除原角色</el-checkbox>
      <template #footer><el-button type="primary" :loading="submitting" @click="submitTransfer">确认迁移</el-button></template>
    </el-dialog>
  </div>
</template>

<script setup>
import { useListPage } from '@/utils/use-list-page'
import { ref, reactive, computed, nextTick, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Search, Plus } from '@element-plus/icons-vue'
import request from '@/utils/request'
import { useUserStore } from '@/store/user'
const roleUser=useUserStore()
const canSort=computed(()=>roleUser.userInfo?.roleCodes?.includes('ROLE_ADMIN'))
const sortVisible=ref(false),sortSaving=ref(false),sortRows=ref([]),dragIndex=ref(null)
async function openSort(){await loadData();sortRows.value=[...roles.value];sortVisible.value=true}
function moveRole(from,to){if(sortSaving.value || to<0 || to>=sortRows.value.length)return;const [row]=sortRows.value.splice(from,1);sortRows.value.splice(to,0,row)}
function dropRole(index){if(dragIndex.value!==null)moveRole(dragIndex.value,index);dragIndex.value=null}
async function saveSort(){sortSaving.value=true;try{await request.put('/roles/display-order',sortRows.value.map(r=>r.id));sortVisible.value=false;await loadData();ElMessage.success('角色顺序已保存')}finally{sortSaving.value=false}}
const transferVisible=ref(false),transferSource=ref(null),targetRoleId=ref(null),deleteSource=ref(false)
const transferMembers=ref([]),selectedMembers=ref([])
function selectMembers(rows) {
  selectedMembers.value=rows.map(r=>r.id)
  if (selectedMembers.value.length!==transferMembers.value.length) deleteSource.value=false
}
async function openTransfer(row) {
  transferMembers.value=[];selectedMembers.value=[]
  transferSource.value=row;targetRoleId.value=null;deleteSource.value=false;transferVisible.value=true
  const res=await request.get(`/roles/${row.id}/members`)
  transferMembers.value=res.data
}
async function submitTransfer() {
  if (!targetRoleId.value) return ElMessage.warning('请选择目标角色')
    if (!selectedMembers.value.length) return ElMessage.warning('请勾选需要转出的人员')
  submitting.value=true
  try {
    await request.post(`/roles/${transferSource.value.id}/transfer`,{targetRoleId:targetRoleId.value,deleteSource:deleteSource.value,employeeIds:selectedMembers.value})
    ElMessage.success('迁移完成，请相关人员重新登录刷新权限')
    transferVisible.value=false
    await loadData()
  } finally {submitting.value=false}
}
import {
  listRoles, createRole, updateRole, deleteRole, getPermissionTree
} from '@/api/system'

const keyword = ref('')
const dialogVisible = ref(false)
const permissionVisible = ref(false)
const isEdit = ref(false)
const loading = ref(false)
const submitting = ref(false)

const roles = ref([])
const permissionTree = ref([])
const currentRole = ref(null)
const permTreeRef = ref(null)
const rolePermTreeRef = ref(null)

const form = reactive({ id: null, name: '', code: '', desc: '', status: 1, permissionIds: [] })

const filteredRoles = computed(() => {
  return roles.value.filter((r) =>
    !keyword.value || r.name.includes(keyword.value) || r.code.includes(keyword.value)
  )
})

const loadData = async () => {
  loading.value = true
  try {
    const res = await listRoles()
    roles.value = res.data || []
  } finally {
    loading.value = false
  }
}

const loadPermissionTree = async () => {
  const res = await getPermissionTree()
  permissionTree.value = res.data || []
}

const openDialog = (row) => {
  if (row) {
    isEdit.value = true
    Object.assign(form, {
      id: row.id,
      name: row.name,
      code: row.code,
      desc: row.desc || '',
      status: row.status === '停用' ? 0 : 1,
      permissionIds: row.permissionIds || []
    })
  } else {
    isEdit.value = false
    Object.assign(form, { id: null, name: '', code: '', desc: '', status: 1, permissionIds: [] })
  }
  dialogVisible.value = true
  // 回填权限树勾选状态
  nextTick(() => {
    rolePermTreeRef.value?.setCheckedKeys(form.permissionIds)
  })
}

const submitForm = async () => {
  if (!form.name) {
    ElMessage.warning('请输入角色名称')
    return
  }
  const payload = {
    name: form.name,
    code: form.code || null,
    desc: form.desc || null,
    status: form.status,
    permissionIds: rolePermTreeRef.value?.getCheckedKeys() || []
  }
  submitting.value = true
  try {
    if (isEdit.value) {
      await updateRole(form.id, payload)
      ElMessage.success('角色已更新')
    } else {
      await createRole(payload)
      ElMessage.success('角色已添加')
    }
    dialogVisible.value = false
    await loadData()
  } finally {
    submitting.value = false
  }
}

const openPermission = (row) => {
  currentRole.value = row
  permissionVisible.value = true
  nextTick(() => {
    permTreeRef.value?.setCheckedKeys(row.permissionIds || [])
  })
}

const savePermission = async () => {
  const keys = permTreeRef.value?.getCheckedKeys() || []
  submitting.value = true
  try {
    // 仅保存叶子节点权限 ID（父节点仅用于展示层级）
    await updateRole(currentRole.value.id, {
      name: currentRole.value.name,
      code: currentRole.value.code,
      desc: currentRole.value.desc || null,
      status: currentRole.value.status === '停用' ? 0 : 1,
      permissionIds: keys
    })
    ElMessage.success('权限已保存')
    permissionVisible.value = false
    await loadData()
  } finally {
    submitting.value = false
  }
}

const handleDelete = async (row) => {
  if (row.memberCount > 0) { openTransfer(row);deleteSource.value=true;return }
  await ElMessageBox.confirm(`确定删除角色「${row.name}」吗？`, '提示', {
    type: 'warning',
    confirmButtonText: '删除',
    cancelButtonText: '取消'
  })
  await deleteRole(row.id)
  ElMessage.success('已删除')
  await loadData()
}

onMounted(() => {
  loadData()
  loadPermissionTree()
})
const { currentPage, pagedRows } = useListPage(filteredRoles, [keyword])
</script>

<style scoped>
.role-actions {
  display: grid;
  grid-template-columns: repeat(2, 76px);
  gap: 8px 12px;
  align-items: center;
  padding: 4px 0;
}
.role-actions .el-button {
  margin: 0;
  justify-content: flex-start;
  white-space: nowrap;
}
.toolbar { display: flex; gap: 12px; margin-bottom: 16px; }
.pager { margin-top: 16px; justify-content: flex-end; }
.section-title {
  font-size: 15px;
  font-weight: 600;
  color: #303133;
  margin-bottom: 16px;
  padding-bottom: 8px;
  border-bottom: 1px solid #f0f2f5;
}

.perm-select {
  width: 100%;
  max-height: 320px;
  overflow-y: auto;
  border: 1px solid #e4e7ed;
  border-radius: 6px;
  padding: 8px;
}
</style>
