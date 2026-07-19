import http from "./index"
import type { ApiResponse } from "@/lib/utils"
import type { ChatMessage } from "@/types"

export interface SendMessageParams {
  content: string
  mode: "offline" | "online"
  history?: { role: string; content: string }[]
}

export interface SendMessageResult {
  message: ChatMessage
  mode: "offline" | "online"
}

/** 发送对话消息 */
export function sendMessage(params: SendMessageParams): Promise<ApiResponse<SendMessageResult>> {
  return http.post("/chat/send", params) as Promise<ApiResponse<SendMessageResult>>
}

/** 获取对话历史 */
export function getChatHistory(sessionId?: string): Promise<ApiResponse<ChatMessage[]>> {
  return http.get("/chat/history", { params: { sessionId } }) as Promise<ApiResponse<ChatMessage[]>>
}
