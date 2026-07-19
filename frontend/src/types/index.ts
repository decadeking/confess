/** 消息角色 */
export type MessageRole = "user" | "assistant"

/** 运行模式 */
export type RunMode = "offline" | "online"

/** 对话消息 */
export interface ChatMessage {
  id: string
  role: MessageRole
  content: string
  timestamp: number
  sources?: SourceReference[]
}

/** 引用来源 */
export interface SourceReference {
  docId: string
  title: string
  snippet: string
  score?: number
}

/** 笔记 */
export interface Note {
  id: number
  title: string
  content: string
  createdAt: string
  updatedAt: string
}

/** 用户信息 */
export interface UserInfo {
  id: number
  username: string
  token: string
}

/** 网络状态 */
export interface NetworkStatus {
  online: boolean
  mode: RunMode
}
