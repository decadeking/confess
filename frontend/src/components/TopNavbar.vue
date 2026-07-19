<script setup lang="ts">
import { useChatStore } from "@/stores/chat"
import { useNetwork } from "@vueuse/core"
import { watch } from "vue"
import { Wifi, WifiOff } from "lucide-vue-next"

const { isOnline } = useNetwork()
const chatStore = useChatStore()

watch(isOnline, (online) => {
  chatStore.setMode(online ? "online" : "offline")
}, { immediate: true })
</script>

<template>
  <header
    class="sticky top-0 z-20 flex h-12 items-center justify-between border-b bg-[var(--color-bg-surface)] px-4"
    style="border-color: var(--color-border-default); box-shadow: 0 1px 2px rgba(0,0,0,0.04)">
    <!-- 面包屑 / 标题 -->
    <div class="flex items-center gap-2 text-sm" style="color: var(--color-text-muted)">
      <span style="color: var(--color-text-primary)">小意 · 个人学习知识库</span>
    </div>

    <!-- 右侧功能区：网络状态 + 登录 -->
    <div class="flex items-center gap-3">
      <!-- 网络状态指示 -->
      <div class="flex items-center gap-1.5 text-xs" style="color: var(--color-text-muted)">
        <Wifi v-if="isOnline" class="h-3.5 w-3.5" style="color: var(--color-state-success)" />
        <WifiOff v-else class="h-3.5 w-3.5" style="color: var(--color-state-error)" />
        <span>{{ isOnline ? "联网 · RAG" : "离线 · 关键字" }}</span>
      </div>

      <!-- 占位登录入口 -->
      <button
        class="rounded-md px-3 py-1 text-xs transition-colors hover:bg-slate-50"
        style="color: var(--color-text-muted); border: 1px solid var(--color-border-default)">
        登录
      </button>
    </div>
  </header>
</template>
