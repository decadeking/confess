<script setup lang="ts">
import { useChatStore } from "@/stores/chat"
import { useAuthStore } from "@/stores/auth"
import { useNetwork } from "@vueuse/core"
import { useRouter, useRoute } from "vue-router"
import { watch } from "vue"
import { Wifi, WifiOff, LogOut, Settings } from "lucide-vue-next"

const { isOnline } = useNetwork()
const chatStore = useChatStore()
const authStore = useAuthStore()
const router = useRouter()
const route = useRoute()

watch(isOnline, (online) => {
  chatStore.setMode(online ? "online" : "offline")
}, { immediate: true })

function handleLogout() {
  authStore.logout()
  router.push("/login")
}
</script>

<template>
  <header
    class="sticky top-0 z-20 flex h-12 items-center justify-between border-b bg-[var(--color-bg-surface)] px-4"
    style="border-color: var(--color-border-default); box-shadow: 0 1px 2px rgba(0,0,0,0.04)">
    <!-- 面包屑 / 标题 -->
    <div class="flex items-center gap-2 text-sm" style="color: var(--color-text-muted)">
      <span style="color: var(--color-text-primary)">小意 · 个人学习知识库</span>
    </div>

    <!-- 右侧功能区 -->
    <div class="flex items-center gap-3">
      <!-- 网络状态指示 -->
      <div class="flex items-center gap-1.5 text-xs" style="color: var(--color-text-muted)">
        <Wifi v-if="isOnline" class="h-3.5 w-3.5" style="color: var(--color-state-success)" />
        <WifiOff v-else class="h-3.5 w-3.5" style="color: var(--color-state-error)" />
        <span>{{ isOnline ? "联网 · RAG" : "离线 · 关键字" }}</span>
      </div>

      <!-- 设置入口 -->
      <button
        v-if="authStore.isLoggedIn"
        @click="router.push('/settings')"
        class="flex h-7 w-7 items-center justify-center rounded-md transition-colors hover:bg-slate-50"
        :class="{ 'bg-blue-50': route.path === '/settings' }"
        style="color: var(--color-text-muted)"
        title="设置"
      >
        <Settings class="h-3.5 w-3.5" />
      </button>

      <!-- 用户信息 + 登出 -->
      <div v-if="authStore.isLoggedIn" class="flex items-center gap-2">
        <span class="text-xs" style="color: var(--color-text-primary)">
          {{ authStore.nickname || authStore.username }}
        </span>
        <button
          @click="handleLogout"
          class="flex h-7 w-7 items-center justify-center rounded-md transition-colors hover:bg-red-50"
          style="color: var(--color-state-error)"
          title="退出登录"
        >
          <LogOut class="h-3.5 w-3.5" />
        </button>
      </div>

      <button
        v-else
        @click="router.push('/login')"
        class="rounded-md px-3 py-1 text-xs transition-colors hover:bg-slate-50"
        style="color: var(--color-text-muted); border: 1px solid var(--color-border-default)">
        登录
      </button>
    </div>
  </header>
</template>
