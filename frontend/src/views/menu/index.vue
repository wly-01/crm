<template>
 <el-card><template #header>{{ node?.name || '菜单不可用' }}</template>
  <template v-if="node"><p>权限编码：{{ node.code }}</p><el-alert title="该菜单已启用，但尚未配置对应的业务页面。" type="info" :closable="false" /></template>
  <el-empty v-else description="菜单已停用、已删除或没有访问权限" />
 </el-card>
</template>
<script setup>
import {computed,onMounted,watch} from 'vue'
import {useRoute,useRouter} from 'vue-router'
import {useThemeStore} from '@/store/theme'
import {useUserStore} from '@/store/user'
import {buildNavigation} from '@/utils/navigation'
const route=useRoute(),router=useRouter(),theme=useThemeStore(),user=useUserStore()
onMounted(()=>theme.refreshPermissionTree(true))
const node=computed(()=>{
 const tree=buildNavigation(theme.permissionTree,router.options.routes.find(r=>r.path==='/')?.children || [],user.userInfo)
 function find(items){for(const n of items){if(String(n.id)===route.params.id)return n;const child=find(n.children || []);if(child)return child}}
 const menu=find(tree)
 return menu ? {name:menu.meta.title,code:menu.path,fullPath:menu.fullPath} : null
})
watch(node,menu=>{
 if(menu?.fullPath && !menu.fullPath.startsWith('/menu/')) router.replace(menu.fullPath)
},{immediate:true})
</script>
