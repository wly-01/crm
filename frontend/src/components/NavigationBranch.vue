<template>
  <el-sub-menu v-if="item.children?.length" :index="item.fullPath">
    <template #title><el-icon><component :is="item.meta.icon" /></el-icon><span>{{ item.meta.title }}</span></template>
    <NavigationBranch v-for="child in item.children" :key="child.id" :item="child" />
  </el-sub-menu>
  <el-menu-item v-else :index="item.fullPath">
    <el-icon><component :is="item.meta.icon" /></el-icon><template #title>{{ item.meta.title }}</template>
  </el-menu-item>
</template>
<script setup>
defineProps({item:{type:Object,required:true}})
</script>
