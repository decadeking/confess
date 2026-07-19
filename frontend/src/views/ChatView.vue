<script setup lang="ts">
import { ref, nextTick, watch } from "vue"
import { useChatStore } from "@/stores/chat"
import { useNetwork } from "@vueuse/core"
import { Send, Loader2 } from "lucide-vue-next"
import { sendMessage } from "@/api/chat"
import type { ChatMessage } from "@/types"

const chatStore = useChatStore()
const { isOnline } = useNetwork()
const inputText = ref("")
const messagesContainer = ref<HTMLElement | null>(null)

function scrollToBottom() {
  nextTick(() => {
    if (messagesContainer.value) {
      messagesContainer.value.scrollTop = messagesContainer.value.scrollHeight
    }
  })
}

function generateId(): string {
  return Date.now().toString(36) + Math.random().toString(36).slice(2, 9)
}

async function handleSend() {
  const content = inputText.value.trim()
  if (!content || chatStore.isLoading) return

  const userMsg: ChatMessage = {
    id: generateId(),
    role: "user",
    content,
    timestamp: Date.now(),
  }
  chatStore.addMessage(userMsg)
  inputText.value = ""
  scrollToBottom()

  const mode = isOnline.value ? "online" : "offline"
  chatStore.setMode(mode)
  chatStore.isLoading = true

  try {
    const res = await sendMessage({
      content,
      mode,
      history: chatStore.messages.slice(0, -1).map((m) => ({
        role: m.role,
        content: m.content,
      })),
    })

    if (res.data?.message) {
      chatStore.addMessage(res.data.message)
    }
  } catch {
    const fallback: ChatMessage = {
      id: generateId(),
      role: "assistant",
      content: `[${mode === "offline" ? "离线关键字匹配" : "联网RAG检索"}] 当前暂无匹配内容。小意正在学习更多知识...`,
      timestamp: Date.now(),
    }
    chatStore.addMessage(fallback)
  } finally {
    chatStore.isLoading = false
    scrollToBottom()
  }
}

watch(() => chatStore.messages.length, scrollToBottom)
</script>

<template>
  <div class="flex h-full flex-col">
    <!-- 消息列表 -->
    <div
      ref="messagesContainer"
      class="flex-1 overflow-y-auto px-6 py-4"
    >
      <!-- 空状态：欢迎提示 -->
      <div
        v-if="chatStore.messages.length === 0"
        class="flex h-full flex-col items-center justify-center"
      >
        <div class="mb-4 flex h-16 w-16 items-center justify-center rounded-full bg-blue-50">
          <span class="text-2xl font-bold" style="color: var(--color-accent-primary)">小意</span>
        </div>
        <h2
          class="mb-2 text-xl font-medium tracking-tight"
          style="color: var(--color-text-primary)"
        >
          what should we work in XiaoYi
        </h2>
        <p class="max-w-md text-center text-sm leading-relaxed" style="color: var(--color-text-muted)">
          向小意输入你的问题或学习材料。离线模式下自动关键字匹配，联网模式下启用语义检索 + LLM 推理。
        </p>

        <!-- 模式提示 -->
        <div
          class="mt-6 flex items-center gap-2 rounded-lg border px-4 py-2 text-xs"
          style="border-color: var(--color-border-default); color: var(--color-text-muted)"
        >
          <span class="inline-block h-1.5 w-1.5 rounded-full"
            :class="isOnline ? 'bg-[var(--color-state-success)]' : 'bg-[var(--color-state-error)]'" />
          {{ isOnline ? "联网模式：支持 RAG 语义检索 + LLM 推理" : "离线模式：仅支持 MySQL 关键字模糊匹配" }}
        </div>
      </div>

      <!-- 消息列表 -->
      <div v-else class="mx-auto max-w-[42rem] space-y-4">
        <div
          v-for="msg in chatStore.messages"
          :key="msg.id"
          class="flex"
          :class="msg.role === 'user' ? 'justify-end' : 'justify-start'"
        >
          <div
            class="max-w-[80%] rounded-lg px-4 py-2.5 text-sm leading-relaxed"
            :class="msg.role === 'user'
              ? 'bg-[var(--color-accent-primary)] text-white'
              : 'bg-[var(--color-bg-surface)] border'
            "
            :style="msg.role === 'assistant' ? { borderColor: 'var(--color-border-default)' } : {}"
          >
            {{ msg.content }}
          </div>
        </div>

        <!-- 加载动画 -->
        <div v-if="chatStore.isLoading" class="flex justify-start">
          <div
            class="flex items-center gap-2 rounded-lg border px-4 py-2.5 text-sm"
            style="border-color: var(--color-border-default); color: var(--color-text-muted)"
          >
            <Loader2 class="h-3.5 w-3.5 animate-spin" />
            {{ chatStore.mode === "online" ? "正在检索语义库并进行推理..." : "正在匹配本地知识库..." }}
          </div>
        </div>
      </div>
    </div>

    <!-- 输入区域 -->
    <div
      class="border-t bg-[var(--color-bg-surface)] px-6 py-3"
      style="border-color: var(--color-border-default)"
    >
      <div class="mx-auto flex max-w-[42rem] items-center gap-2">
        <input
          v-model="inputText"
          type="text"
          placeholder="输入你的问题或学习内容..."
          class="flex-1 rounded-md border bg-[var(--color-bg-base)] px-3 py-2 text-sm outline-none transition-colors focus:border-[var(--color-accent-primary)]"
          style="border-color: var(--color-border-default); color: var(--color-text-primary)"
          @keydown.enter="handleSend"
        />
        <button
          @click="handleSend"
          :disabled="!inputText.trim() || chatStore.isLoading"
          class="flex h-9 w-9 items-center justify-center rounded-md transition-colors disabled:opacity-40"
          style="background: var(--color-accent-primary); color: white"
        >
          <Send class="h-4 w-4" />
        </button>
      </div>
    </div>
  </div>
</template>
