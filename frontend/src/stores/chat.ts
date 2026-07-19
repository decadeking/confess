import { defineStore } from "pinia"
import { ref, computed } from "vue"
import type { ChatMessage, RunMode } from "@/types"

export const useChatStore = defineStore("chat", () => {
  const messages = ref<ChatMessage[]>([])
  const isLoading = ref(false)
  const mode = ref<RunMode>("offline")

  const lastMessage = computed(() => messages.value.at(-1) ?? null)

  function addMessage(msg: ChatMessage) {
    messages.value.push(msg)
  }

  function clearMessages() {
    messages.value = []
  }

  function setMode(m: RunMode) {
    mode.value = m
  }

  return { messages, isLoading, mode, lastMessage, addMessage, clearMessages, setMode }
})
