import http from "./index"
import type { ApiResponse } from "@/lib/utils"
import type { ChatMessage, SourceReference } from "@/types"

export interface SendMessageParams {
  content: string
  mode: "offline" | "online"
  sessionId?: string
  history?: { role: string; content: string }[]
}

export interface SendMessageResult {
  message: ChatMessage
  sessionId: string
  mode: "offline" | "online"
}

/** 发送对话消息（同步） */
export function sendMessage(params: SendMessageParams): Promise<ApiResponse<SendMessageResult>> {
  return http.post("/chat/send", params) as Promise<ApiResponse<SendMessageResult>>
}

/** 获取对话历史 */
export function getChatHistory(sessionId?: string): Promise<ApiResponse<ChatMessage[]>> {
  return http.get("/chat/history", { params: { sessionId } }) as Promise<ApiResponse<ChatMessage[]>>
}

/** 新建会话 */
export function newSession(): Promise<ApiResponse<{ sessionId: string }>> {
  return http.post("/chat/sessions") as Promise<ApiResponse<{ sessionId: string }>>
}

/** 会话列表项 */
export interface ChatSessionItem {
  sessionId: string
  title: string
  messageCount: number
  lastTimestamp: number
}

/** 列出当前用户所有会话 */
export function listSessions(): Promise<ApiResponse<ChatSessionItem[]>> {
  return http.get("/chat/sessions") as Promise<ApiResponse<ChatSessionItem[]>>
}

/** 删除指定会话 */
export function deleteSession(sessionId: string): Promise<ApiResponse<{ deleted: boolean; sessionId: string }>> {
  return http.delete(`/chat/sessions/${encodeURIComponent(sessionId)}`) as Promise<ApiResponse<{ deleted: boolean; sessionId: string }>>
}

/** SSE 流式事件回调 */
export interface StreamHandlers {
  onMeta?: (isRag: boolean, sources: SourceReference[]) => void
  onDelta?: (chunk: string) => void
  onDone?: (payload: { id: string; timestamp: number; isRag: boolean; mode: string }) => void
  onError?: (message: string) => void
}

/**
 * 流式发送消息：使用 fetch + ReadableStream 解析 SSE
 * 不用 EventSource 是因为 EventSource 不支持 POST + Authorization header
 */
export async function sendMessageStream(
  params: SendMessageParams,
  handlers: StreamHandlers,
  signal?: AbortSignal,
): Promise<void> {
  const token = localStorage.getItem("xiaoYi_token") || ""
  const resp = await fetch("/api/chat/stream", {
    method: "POST",
    headers: {
      "Content-Type": "application/json",
      Authorization: token ? `Bearer ${token}` : "",
    },
    body: JSON.stringify(params),
    signal,
  })

  // 401/403：token 失效，清理后跳登录
  if (resp.status === 401 || resp.status === 403) {
    localStorage.removeItem("xiaoYi_token")
    localStorage.removeItem("xiaoYi_user")
    localStorage.removeItem("xiaoYi_session_id")
    handlers.onError?.("登录已过期，请重新登录")
    // 延迟跳转，让用户看到提示
    setTimeout(() => {
      window.location.href = "/login"
    }, 800)
    return
  }

  if (!resp.ok || !resp.body) {
    handlers.onError?.(`HTTP ${resp.status}`)
    return
  }

  const reader = resp.body.getReader()
  const decoder = new TextDecoder("utf-8")
  let buf = ""
  let streamEnded = false

  // 空闲超时保护：60 秒没收到任何新数据则强制结束（防止服务端异常卡死）
  const IDLE_TIMEOUT_MS = 60_000
  let idleTimer: ReturnType<typeof setTimeout> | null = null
  const resetIdleTimer = () => {
    if (idleTimer) clearTimeout(idleTimer)
    idleTimer = setTimeout(() => {
      if (!streamEnded) {
        streamEnded = true
        try { reader.cancel() } catch { /* ignore */ }
        handlers.onError?.("推理超时，请稍后重试")
      }
    }, IDLE_TIMEOUT_MS)
  }
  resetIdleTimer()

  try {
    while (!streamEnded) {
      const { done, value } = await reader.read()
      if (done) break
      resetIdleTimer()
      buf += decoder.decode(value, { stream: true })

      // 按双换行切事件
      let idx: number
      while ((idx = buf.indexOf("\n\n")) !== -1) {
        const rawEvent = buf.slice(0, idx)
        buf = buf.slice(idx + 2)

        let event = "message"
        let data = ""
        for (const line of rawEvent.split("\n")) {
          if (line.startsWith("event:")) event = line.slice(6).trim()
          else if (line.startsWith("data:")) data += line.slice(5).trim()
        }
        if (!data) continue

        try {
          const json = JSON.parse(data)
          if (event === "meta") {
            handlers.onMeta?.(!!json.is_rag, (json.sources || []) as SourceReference[])
          } else if (event === "delta") {
            handlers.onDelta?.(json.content || "")
          } else if (event === "done") {
            handlers.onDone?.(json)
            // 收到 done 立即结束循环，不等 reader.read() 返回 done=true
            // 否则 SpringBoot SseEmitter.complete() 关闭连接的延迟会让前端卡住
            streamEnded = true
            try { await reader.cancel() } catch { /* ignore */ }
            break
          } else if (event === "error") {
            handlers.onError?.(json.message || "未知错误")
            streamEnded = true
            try { await reader.cancel() } catch { /* ignore */ }
            break
          }
        } catch {
          // 忽略无法解析的事件
        }
      }
    }
  } finally {
    if (idleTimer) clearTimeout(idleTimer)
  }
}
