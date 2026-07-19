<script setup lang="ts">
import { useChatStore } from "@/stores/chat"
import { useRoute } from "vue-router"
import { computed } from "vue"
import { MessageSquare } from "lucide-vue-next"

const chatStore = useChatStore()
const route = useRoute()

const isChatView = computed(() => route.path === "/chat")
</script>

<template>
  <aside
    v-if="isChatView && chatStore.messages.length > 0"
    class="w-64 border-l bg-[var(--color-bg-surface)] overflow-y-auto p-4"
    style="border-color: var(--color-border-default)">
    <h3 class="mb-3 flex items-center gap-1.5 text-xs font-medium uppercase tracking-wider"
      style="color: var(--color-text-muted)">
      <MessageSquare class="h-3.5 w-3.5" />
      对话上下文
    </h3>

    <div class="space-y-2">
      <p class="text-xs leading-relaxed" style="color: var(--color-text-muted)">
        共 {{ chatStore.messages.length }} 条消息
      </p>
      <p class="text-xs leading-relaxed" style="color: var(--color-text-muted)">
        当前模式：{{ chatStore.mode === "online" ? "联网 · RAG推理" : "离线 · 关键字检索" }}
      </p>
    </div>
  </aside>
</template>
