<script setup lang="ts">
import { useChatStore } from "@/stores/chat"
import { useRoute, useRouter } from "vue-router"
import { MessageSquare, StickyNote, BookOpen, Settings } from "lucide-vue-next"
import { cn } from "@/lib/utils"

const chatStore = useChatStore()
const route = useRoute()
const router = useRouter()

const navItems = [
  { path: "/chat", label: "对话", icon: MessageSquare },
  { path: "/notes", label: "笔记", icon: StickyNote },
  { path: "/knowledge", label: "知识库", icon: BookOpen },
  { path: "/settings", label: "设置", icon: Settings },
]

function isActive(path: string) {
  return route.path === path
}
</script>

<template>
  <aside class="flex w-56 flex-col border-r bg-[var(--color-bg-surface)]"
    style="border-color: var(--color-border-default)">
    <!-- Logo 区域 -->
    <div class="flex h-14 items-center gap-2 border-b px-4"
      style="border-color: var(--color-border-default)">
      <BookOpen class="h-5 w-5" style="color: var(--color-accent-primary)" />
      <span class="text-sm font-semibold tracking-tight" style="color: var(--color-text-primary)">
        小意
      </span>
    </div>

    <!-- 导航项 -->
    <nav class="flex-1 space-y-1 overflow-y-auto p-3">
      <button
        v-for="item in navItems"
        :key="item.path"
        @click="router.push(item.path)"
        :class="cn(
          'flex w-full items-center gap-3 rounded-md px-3 py-2 text-sm transition-colors',
          isActive(item.path)
            ? 'bg-blue-50 text-[var(--color-accent-primary)]'
            : 'text-[var(--color-text-muted)] hover:bg-slate-50 hover:text-[var(--color-text-primary)]'
        )"
      >
        <component :is="item.icon" class="h-4 w-4" />
        {{ item.label }}
      </button>
    </nav>

    <!-- 底部状态 -->
    <div class="border-t p-3" style="border-color: var(--color-border-default)">
      <div class="flex items-center gap-2 text-xs" style="color: var(--color-text-muted)">
        <span class="inline-block h-1.5 w-1.5 rounded-full"
          :class="chatStore.mode === 'online' ? 'bg-[var(--color-state-success)]' : 'bg-[var(--color-state-error)]'" />
        {{ chatStore.mode === "online" ? "在线模式" : "离线模式" }}
      </div>
    </div>
  </aside>
</template>
