<template>
 <div class="business-page" v-loading="todos.loading">
  <BusinessHeader title="待办事项" description="根据当前业务状态生成，处理完成后自动消失。提醒规则不代替合同或实际约定期限。"><el-button :loading="todos.loading" @click="todos.refresh">刷新</el-button></BusinessHeader>
  <el-alert v-if="todos.error" :title="todos.error" type="error" :closable="false"/>
  <div class="business-stat-grid"><div v-for="s in stats" :key="s.label" class="business-stat"><div class="business-stat-label">{{s.label}}</div><div class="business-stat-value">{{s.value}}</div></div></div>
  <el-card shadow="never"><div class="toolbar"><el-radio-group v-model="range" @change="page=1"><el-radio-button value="all">全部待办</el-radio-button><el-radio-button value="today">今日及超时</el-radio-button><el-radio-button value="overdue">仅超时</el-radio-button></el-radio-group><el-select v-model="type" placeholder="全部类型" clearable style="width:180px" @change="page=1"><el-option v-for="(count,name) in todos.data?.counts||{}" :key="name" :value="name" :label="name+'（'+count+'）'"/></el-select><el-input v-model="keyword" placeholder="搜索内容 / 客户" clearable style="width:250px" @input="page=1"/></div>
  <el-table :data="filtered.slice((page-1)*10,page*10)" stripe><el-table-column prop="type" label="类型" width="120"/><el-table-column prop="title" label="待办内容" min-width="260"/><el-table-column prop="customer" label="关联客户" min-width="200"/><el-table-column prop="assignee" label="处理角色 / 负责人" min-width="170"/><el-table-column label="提醒时间" width="175"><template #default="{row}">{{formatDateTime(row.dueAt)}}</template></el-table-column><el-table-column label="状态" width="100"><template #default="{row}"><el-tag :type="row.overdue?'danger':'info'">{{row.overdue?'已超时':'待处理'}}</el-tag></template></el-table-column><el-table-column prop="rule" label="依据" min-width="250"/><el-table-column label="操作" width="130" fixed="right"><template #default="{row}"><el-button type="primary" link @click="router.push({path:row.path,query:row.query})">{{row.action}}</el-button></template></el-table-column></el-table><el-pagination v-model:current-page="page" :total="filtered.length" :page-size="10" layout="total,prev,pager,next" background style="margin-top:20px;justify-content:flex-end"/>
  </el-card><el-collapse style="margin-top:20px"><el-collapse-item title="提醒规则与完成方式"><p v-for="rule in todos.data?.rules||[]" :key="rule">{{rule}}</p><p>请进入对应业务页面完成实际操作。待办页不提供独立“完成”或“忽略”，避免隐藏仍未处理的业务。</p></el-collapse-item></el-collapse>
 </div>
</template>
<script setup>
import {formatDateTime} from '@/utils/date-time'
import {ref,computed,onMounted,watch} from 'vue'
import {useRouter,useRoute} from 'vue-router'
import BusinessHeader from '@/components/BusinessHeader.vue'
import {useTodoStore} from '@/store/todos'
const todos=useTodoStore(),router=useRouter(),route=useRoute(),type=ref(String(route.query.type||'')),keyword=ref(''),range=ref('all'),page=ref(1)
const items=computed(()=>todos.data?.items||[])
const filtered=computed(()=>items.value.filter(t=>(!type.value||t.type===type.value)&&(!keyword.value||(t.title+t.customer).includes(keyword.value))&&(range.value==='all'||range.value==='overdue'&&t.overdue||range.value==='today'&&t.dueAt?.slice(0,10)<=todos.data.today)))
const stats=computed(()=>[{label:'全部待处理',value:todos.data?.total??'—'},{label:'已超时',value:todos.data?.overdue??'—'},{label:'今日提醒',value:todos.data?items.value.filter(t=>t.dueAt?.slice(0,10)===todos.data.today).length:'—'},{label:'今日本人跟进记录',value:todos.data?.followedToday??'—'}])
watch(()=>route.query.type,v=>{type.value=String(v||'');page.value=1})
onMounted(todos.refresh)
</script>
<style scoped>.toolbar{display:flex;gap:16px;align-items:center;flex-wrap:wrap;margin-bottom:20px}</style>
