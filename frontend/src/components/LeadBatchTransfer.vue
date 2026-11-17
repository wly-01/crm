<template>
  <el-button :disabled="!ids.length" :link="single" :type="single ? 'primary' : 'default'" :size="single ? 'small' : 'default'" @click="open">{{ single ? '分配' : (fromPool ? '批量分配' : '批量交接') }}<template v-if="!single">（{{ ids.length }}）</template></el-button>
  <el-dialog v-model="visible" :title="single ? '分配线索' : (fromPool ? '批量分配线索池' : '交接给同部门同事')" width="440px" append-to-body>
    <p v-if="single">已选 1 条线索，确认后转给所选销售人员。</p>
    <p v-else>已选 {{ ids.length }} 条线索，确认后整批转给所选销售部门的员工。</p>
    <el-select v-model="target" filterable placeholder="选择接收人" style="width:100%;margin:20px 0">
      <el-option v-for="e in targets" :key="e.id" :label="e.name" :value="e.id" />
    </el-select>
    <template #footer><el-button @click="visible=false">取消</el-button><el-button type="primary" :loading="saving" @click="submit">{{ fromPool ? '确认分配' : '确认转交' }}</el-button></template>
  </el-dialog>
</template>
<script setup>
import {ref} from 'vue'
import {ElMessage} from 'element-plus'
import request from '@/utils/request'
const props=defineProps({ids:{type:Array,default:()=>[]},fromPool:Boolean,single:Boolean})
const emit=defineEmits(['done'])
const visible=ref(false),target=ref(null),targets=ref([]),saving=ref(false)
async function open() {
  const res=await request.get(props.fromPool ? '/leads/assignees' : '/leads/handover-targets')
  targets.value=res.data;target.value=null;visible.value=true
}
async function submit() {
  if (!target.value) return ElMessage.warning('请选择接收人')
  saving.value=true
  try {
    await request.post(props.fromPool ? '/leads/pool/assign' : '/leads/handover',{leadIds:props.ids,employeeId:target.value})
    ElMessage.success(props.fromPool ? '线索分配成功' : '批量转交成功');visible.value=false;emit('done')
  } finally {saving.value=false}
}
</script>
