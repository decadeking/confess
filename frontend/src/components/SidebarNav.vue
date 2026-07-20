<script setup lang="ts">
import { useChatStore } from "@/stores/chat"
import { useRoute, useRouter } from "vue-router"
import { MessageSquare, StickyNote, BookOpen, Settings, Plus, Trash2, MessageCircle } from "lucide-vue-next"
import { cn } from "@/lib/utils"
import { onMounted } from "vue"
import { newSession as apiNewSession } from "@/api/chat"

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

/** 新建对话并进入 */
async function handleNewChat() {
  // 本地先清空 + 跳路由
  chatStore.clearMessages()
  chatStore.setSessionId("")
  router.push("/chat")
  try {
    const res = await apiNewSession()
    if (res.data?.sessionId) {
      chatStore.setSessionId(res.data.sessionId)
    }
  } catch {
    // 后端不可用时，本地生成临时 sessionId
    if (!chatStore.sessionId) {
      chatStore.setSessionId(Date.now().toString(36) + Math.random().toString(36).slice(2, 9))
    }
  }
}

/** 点击进入某个会话 */
async function handleEnterSession(sid: string) {
  chatStore.setSessionId(sid)
  chatStore.clearMessages()
  router.push("/chat")
}

/** 删除会话（阻止冒泡） */
async function handleDeleteSession(sid: string, e: Event) {
  e.stopPropagation()
  if (!confirm("确定删除该会话？所有消息将被清除。")) return
  try {
    await chatStore.removeSession(sid)
  } catch {
    alert("删除失败，请稍后重试")
  }
}

/** 格式化时间 */
function formatTime(ts: number): string {
  if (!ts) return ""
  const d = new Date(ts)
  const now = new Date()
  const isToday = d.toDateString() === now.toDateString()
  if (isToday) {
    return d.toLocaleTimeString("zh-CN", { hour: "2-digit", minute: "2-digit" })
  }
  return d.toLocaleDateString("zh-CN", { month: "2-digit", day: "2-digit" })
}

onMounted(() => {
  // 进入应用就拉一次会话列表
  chatStore.fetchSessions()
})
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

    <!-- 顶部导航 + 新对话按钮 -->
    <div class="space-y-1 p-3">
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

      <!-- 新对话按钮 -->
      <button
        @click="handleNewChat"
        class="mt-2 flex w-full items-center gap-2 rounded-md border border-dashed px-3 py-2 text-sm transition-colors hover:bg-blue-50"
        style="border-color: var(--color-border-strong); color: var(--color-accent-primary)"
      >
        <Plus class="h-4 w-4" />
        新对话
      </button>
    </div>

    <!-- 对话历史列表 -->
    <div class="flex-1 overflow-y-auto border-t px-3 py-2"
      style="border-color: var(--color-border-default)">
      <div class="mb-1.5 px-1 text-[10px] font-medium uppercase tracking-wider"
        style="color: var(--color-text-muted)">
        历史对话
      </div>

      <!-- 空状态 -->
      <div v-if="chatStore.sessions.length === 0 && !chatStore.sessionsLoading"
        class="px-2 py-4 text-center text-xs"
        style="color: var(--color-text-muted)">
        暂无历史对话
      </div>

      <!-- 加载中 -->
      <div v-else-if="chatStore.sessionsLoading"
        class="px-2 py-4 text-center text-xs"
        style="color: var(--color-text-muted)">
        加载中...
      </div>

      <!-- 会话列表 -->
      <div v-else class="space-y-0.5">
        <div
          v-for="s in chatStore.sessions"
          :key="s.sessionId"
          @click="handleEnterSession(s.sessionId)"
          :class="cn(
            'group relative flex cursor-pointer items-start gap-2 rounded-md px-2 py-2 text-sm transition-colors',
            s.sessionId === chatStore.sessionId
              ? 'bg-blue-50'
              : 'hover:bg-slate-50'
          )"
          :title="s.title"
        >
          <MessageCircle
            class="mt-0.5 h-3.5 w-3.5 shrink-0"
            :style="{ color: s.sessionId === chatStore.sessionId ? 'var(--color-accent-primary)' : 'var(--color-text-muted)' }"
          />
          <div class="min-w-0 flex-1">
            <div class="truncate text-xs font-medium"
              :style="{ color: s.sessionId === chatStore.sessionId ? 'var(--color-accent-primary)' : 'var(--color-text-primary)' }">
              {{ s.title || '新对话' }}
            </div>
            <div class="mt-0.5 flex items-center gap-1.5 text-[10px]"
              style="color: var(--color-text-muted)">
              <span>{{ s.messageCount }} 条</span>
              <span v-if="formatTime(s.lastTimestamp)">· {{ formatTime(s.lastTimestamp) }}</span>
            </div>
          </div>

          <!-- 删除按钮（悬停显示） -->
          <button
            @click="handleDeleteSession(s.sessionId, $event)"
            class="absolute right-1.5 top-1.5 hidden rounded p-1 transition-colors hover:bg-red-50 group-hover:block"
            style="color: var(--color-state-error)"
            title="删除会话"
          >
            <Trash2 class="h-3 w-3" />
          </button>
        </div>
      </div>
    </div>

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
