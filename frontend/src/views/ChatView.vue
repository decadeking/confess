<script setup lang="ts">
import { ref, nextTick, watch, onMounted } from "vue"
import { useChatStore } from "@/stores/chat"
import { useNetwork } from "@vueuse/core"
import { Send, Loader2, RotateCcw, Sparkles, FileText } from "lucide-vue-next"
import { sendMessageStream, getChatHistory, newSession as apiNewSession } from "@/api/chat"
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

async function ensureSession() {
  if (!chatStore.sessionId) {
    try {
      const res = await apiNewSession()
      if (res?.data?.sessionId) {
        chatStore.setSessionId(res.data.sessionId)
      } else {
        chatStore.setSessionId(generateId())
      }
    } catch {
      // 后端不可达：本地生成临时 sessionId，避免阻塞用户输入
      chatStore.setSessionId(generateId())
    }
  }
}

async function loadHistory() {
  if (!chatStore.sessionId) return
  try {
    const res = await getChatHistory(chatStore.sessionId)
    if (res && res.data && res.data.length > 0) {
      chatStore.clearMessages()
      res.data.forEach((m) => {
        chatStore.addMessage({
          id: String(m.id),
          role: m.role,
          content: m.content,
          timestamp: m.timestamp,
        })
      })
      scrollToBottom()
    }
  } catch (err: any) {
    // 后端不可达时给出明确提示，不再 null 卡死
    console.warn("[Chat] loadHistory failed:", err?.message || err)
  }
}

async function handleNewChat() {
  chatStore.newSession(generateId())
  // 同步到后端
  try {
    const res = await apiNewSession()
    if (res.data?.sessionId) chatStore.setSessionId(res.data.sessionId)
  } catch {
    // 忽略
  }
}

async function handleSend() {
  const content = inputText.value.trim()
  if (!content || chatStore.isLoading) return

  await ensureSession()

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

  // 先插入一条空的 assistant 消息，用于流式追加
  const assistantMsg: ChatMessage = {
    id: generateId(),
    role: "assistant",
    content: "",
    timestamp: Date.now(),
    isRag: false,
  }
  chatStore.addMessage(assistantMsg)
  scrollToBottom()

  try {
    await sendMessageStream(
      {
        content,
        mode,
        sessionId: chatStore.sessionId,
        history: chatStore.messages
          .slice(0, -2) // 排除当前 user 和空 assistant
          .map((m) => ({ role: m.role, content: m.content })),
      },
      {
        onMeta: (isRag, sources) => {
          chatStore.setLastAssistantMeta({ isRag, sources })
        },
        onDelta: (chunk) => {
          chatStore.updateLastAssistantContent(chunk)
          scrollToBottom()
        },
        onDone: (payload) => {
          chatStore.setLastAssistantMeta({
            id: payload.id,
            timestamp: payload.timestamp,
            isRag: payload.isRag,
          })
        },
        onError: (msg) => {
          // 把空 assistant 替换为错误信息
          chatStore.updateLastAssistantContent(`[出错] ${msg}`)
        },
      },
    )
  } catch {
    chatStore.updateLastAssistantContent(`[${mode === "offline" ? "离线关键字匹配" : "联网RAG检索"}] 当前暂无匹配内容。小意正在学习更多知识...`)
  } finally {
    chatStore.isLoading = false
    // 如果最终内容为空，移除占位消息
    const last = chatStore.messages[chatStore.messages.length - 1]
    if (last && last.role === "assistant" && !last.content) {
      chatStore.messages.pop()
    }
    scrollToBottom()
    // 刷新侧边栏会话列表（把新会话/最新时间显示出来）
    chatStore.fetchSessions()
  }
}

watch(() => chatStore.messages.length, scrollToBottom)

onMounted(async () => {
  await ensureSession()
  await loadHistory()
})
</script>

<template>
  <div class="flex h-full flex-col">
    <!-- 顶部工具栏 -->
    <div class="flex items-center justify-between border-b px-6 py-2"
      style="border-color: var(--color-border-default)">
      <span class="text-xs" style="color: var(--color-text-muted)">
        Session: {{ chatStore.sessionId ? chatStore.sessionId.slice(0, 8) + "..." : "-" }}
      </span>
      <button
        @click="handleNewChat"
        class="flex items-center gap-1.5 rounded-md px-2 py-1 text-xs transition-colors hover:bg-slate-50"
        style="color: var(--color-text-muted)"
      >
        <RotateCcw class="h-3 w-3" />
        新对话
      </button>
    </div>

    <!-- 消息列表 -->
    <div ref="messagesContainer" class="flex-1 overflow-y-auto px-6 py-4">
      <!-- 空状态：欢迎提示 -->
      <div v-if="chatStore.messages.length === 0" class="flex h-full flex-col items-center justify-center">
        <div class="mb-4 flex h-16 w-16 items-center justify-center rounded-full bg-blue-50">
          <span class="text-2xl font-bold" style="color: var(--color-accent-primary)">小意</span>
        </div>
        <h2 class="mb-2 text-xl font-medium tracking-tight" style="color: var(--color-text-primary)">
          what should we work in XiaoYi
        </h2>
        <p class="max-w-md text-center text-sm leading-relaxed" style="color: var(--color-text-muted)">
          向小意输入你的问题或学习材料。离线模式下自动关键字匹配，联网模式下自动判定普通聊天 / RAG 语义检索。
        </p>

        <div class="mt-6 flex items-center gap-2 rounded-lg border px-4 py-2 text-xs"
          style="border-color: var(--color-border-default); color: var(--color-text-muted)">
          <span class="inline-block h-1.5 w-1.5 rounded-full"
            :class="isOnline ? 'bg-[var(--color-state-success)]' : 'bg-[var(--color-state-error)]'" />
          {{ isOnline ? "联网模式：自动判定 普通/RAG + LLM 推理" : "离线模式：仅支持 MySQL 关键字模糊匹配" }}
        </div>
      </div>

      <!-- 消息列表 -->
      <div v-else class="mx-auto max-w-[42rem] space-y-4">
        <div v-for="msg in chatStore.messages" :key="msg.id" class="flex"
          :class="msg.role === 'user' ? 'justify-end' : 'justify-start'">
          <div class="max-w-[80%]">
            <div class="rounded-lg px-4 py-2.5 text-sm leading-relaxed"
              :class="msg.role === 'user'
                ? 'bg-[var(--color-accent-primary)] text-white'
                : 'bg-[var(--color-bg-surface)] border'"
              :style="msg.role === 'assistant' ? { borderColor: 'var(--color-border-default)' } : {}">
              <pre v-if="msg.role === 'assistant'" class="whitespace-pre-wrap break-words font-sans">{{ msg.content }}</pre>
              <span v-else>{{ msg.content }}</span>
            </div>

            <!-- 来源引用 / 模式标签 -->
            <div v-if="msg.role === 'assistant' && (msg.isRag !== undefined || (msg.sources && msg.sources.length > 0))"
                 class="mt-1.5 flex flex-wrap items-center gap-1.5 px-1">
              <span v-if="msg.isRag !== undefined"
                class="flex items-center gap-1 rounded text-[10px] px-1.5 py-0.5"
                :style="msg.isRag
                  ? { background: 'rgba(59,130,246,0.1)', color: 'var(--color-accent-primary)' }
                  : { background: 'rgba(100,116,139,0.1)', color: 'var(--color-text-muted)' }">
                <Sparkles v-if="msg.isRag" class="h-2.5 w-2.5" />
                {{ msg.isRag ? "RAG 检索" : "普通聊天" }}
              </span>
              <span v-for="(s, i) in (msg.sources || [])" :key="i"
                class="flex items-center gap-1 rounded text-[10px] px-1.5 py-0.5"
                style="background: rgba(100,116,139,0.08); color: var(--color-text-muted)"
                :title="s.snippet">
                <FileText class="h-2.5 w-2.5" />
                {{ s.title || `文档 ${s.docId || s.doc_id}` }}
                <span v-if="s.score">· {{ (s.score * 100).toFixed(0) }}%</span>
              </span>
            </div>
          </div>
        </div>

        <!-- 加载动画 -->
        <div v-if="chatStore.isLoading" class="flex justify-start">
          <div class="flex items-center gap-2 rounded-lg border px-4 py-2.5 text-sm"
            style="border-color: var(--color-border-default); color: var(--color-text-muted)">
            <Loader2 class="h-3.5 w-3.5 animate-spin" />
            {{ chatStore.mode === "online" ? "正在推理..." : "正在匹配本地知识库..." }}
          </div>
        </div>
      </div>
    </div>

    <!-- 输入区域 -->
    <div class="border-t bg-[var(--color-bg-surface)] px-6 py-3"
      style="border-color: var(--color-border-default)">
      <div class="mx-auto flex max-w-[42rem] items-center gap-2">
        <input
          v-model="inputText"
          type="text"
          placeholder="输入你的问题或学习内容... (Enter 发送)"
          class="flex-1 rounded-md border bg-[var(--color-bg-base)] px-3 py-2.5 text-sm outline-none transition-colors focus:border-[var(--color-accent-primary)]"
          style="border-color: var(--color-border-default); color: var(--color-text-primary)"
          @keydown.enter="handleSend"
        />
        <button
          @click="handleSend"
          :disabled="!inputText.trim() || chatStore.isLoading"
          class="flex h-10 items-center gap-1.5 rounded-md px-4 text-sm font-medium transition-colors disabled:opacity-40 disabled:cursor-not-allowed hover:opacity-90"
          style="background: #2563eb; color: #ffffff; border: 1px solid #1d4ed8;"
          title="发送消息"
        >
          <Send class="h-4 w-4" />
          <span>发送</span>
        </button>
      </div>
    </div>
  </div>
</template>
