<script setup lang="ts">
import { computed } from "vue"
import { useRoute } from "vue-router"
import AppLayout from "@/components/AppLayout.vue"
import { useAuthStore } from "@/stores/auth"

const route = useRoute()
const authStore = useAuthStore()

// 登录页不套布局；未登录也只渲染裸路由（守卫会跳转）
const useLayout = computed(() => {
  if (route.path === "/login") return false
  return authStore.isLoggedIn
})
</script>

<template>
  <AppLayout v-if="useLayout" />
  <router-view v-else />
</template>
