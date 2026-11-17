<template>
  <router-view />
</template>

<script setup>
import { onMounted } from 'vue'
import { useThemeStore } from '@/store/theme'
import { getToken, getUser } from '@/utils/auth'

const themeStore = useThemeStore()

onMounted(async () => {
  if (getToken() && !getUser()?.handoverOnly) await themeStore.loadTheme()
  themeStore.applyTheme()
})
</script>
