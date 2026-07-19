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
  isRag?: boolean
  sources?: SourceReference[]
}

/** 引用来源 */
export interface SourceReference {
  docId?: string
  doc_id?: string
  title?: string
  snippet?: string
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

/** 学习文档（知识库） */
export interface KnowledgeDoc {
  id: number
  title: string
  content: string
  category?: string
  tags?: string
  sourceType?: string
  createdAt?: string
  updatedAt?: string
}

/** 用户设置 */
export interface UserSettings {
  llmApiKey?: string
  llmBaseUrl?: string
  chatModel?: string
  embeddingModel?: string
  ragTopK?: number
  temperature?: number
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
