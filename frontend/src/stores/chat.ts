import { defineStore } from "pinia"
import { ref, computed } from "vue"
import type { ChatMessage, RunMode } from "@/types"
import { listSessions, deleteSession, type ChatSessionItem } from "@/api/chat"

const SESSION_KEY = "xiaoYi_session_id"

export const useChatStore = defineStore("chat", () => {
  const messages = ref<ChatMessage[]>([])
  const isLoading = ref(false)
  const mode = ref<RunMode>("offline")
  const sessionId = ref<string>(localStorage.getItem(SESSION_KEY) || "")
  const lastIsRag = ref<boolean>(false)
  const sessions = ref<ChatSessionItem[]>([])
  const sessionsLoading = ref(false)

  const lastMessage = computed(() => messages.value.at(-1) ?? null)

  function addMessage(msg: ChatMessage) {
    messages.value.push(msg)
  }

  function updateLastAssistantContent(piece: string) {
    // 找到最后一条 assistant 消息追加
    for (let i = messages.value.length - 1; i >= 0; i--) {
      if (messages.value[i].role === "assistant") {
        messages.value[i].content += piece
        return
      }
    }
  }

  function setLastAssistantMeta(meta: { id?: string; timestamp?: number; isRag?: boolean; sources?: ChatMessage["sources"] }) {
    for (let i = messages.value.length - 1; i >= 0; i--) {
      if (messages.value[i].role === "assistant") {
        if (meta.id) messages.value[i].id = meta.id
        if (meta.timestamp) messages.value[i].timestamp = meta.timestamp
        if (meta.isRag !== undefined) messages.value[i].isRag = meta.isRag
        if (meta.sources) messages.value[i].sources = meta.sources
        lastIsRag.value = !!meta.isRag
        return
      }
    }
  }

  function clearMessages() {
    messages.value = []
  }

  function setMode(m: RunMode) {
    mode.value = m
  }

  function setSessionId(sid: string) {
    sessionId.value = sid
    localStorage.setItem(SESSION_KEY, sid)
  }

  function newSession(sid: string) {
    setSessionId(sid)
    clearMessages()
  }

  /** 拉取会话列表 */
  async function fetchSessions() {
    sessionsLoading.value = true
    try {
      const res = await listSessions()
      sessions.value = res.data || []
    } catch {
      sessions.value = []
    } finally {
      sessionsLoading.value = false
    }
  }

  /** 删除会话；若是当前会话，则清空消息 */
  async function removeSession(sid: string) {
    await deleteSession(sid)
    sessions.value = sessions.value.filter((s) => s.sessionId !== sid)
    if (sessionId.value === sid) {
      clearMessages()
      setSessionId("")
    }
  }

  return {
    messages,
    isLoading,
    mode,
    sessionId,
    lastIsRag,
    sessions,
    sessionsLoading,
    lastMessage,
    addMessage,
    updateLastAssistantContent,
    setLastAssistantMeta,
    clearMessages,
    setMode,
    setSessionId,
    newSession,
    fetchSessions,
    removeSession,
  }
})
