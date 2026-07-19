import http from "./index"
import type { ApiResponse } from "@/lib/utils"
import type { KnowledgeDoc } from "@/types"

export function getDocuments(category?: string): Promise<ApiResponse<KnowledgeDoc[]>> {
  return http.get("/documents", { params: category ? { category } : {} }) as Promise<ApiResponse<KnowledgeDoc[]>>
}

export function getCategories(): Promise<ApiResponse<string[]>> {
  return http.get("/documents/categories") as Promise<ApiResponse<string[]>>
}

export function createDocument(data: Pick<KnowledgeDoc, "title" | "content"> &
  { category?: string; tags?: string }): Promise<ApiResponse<KnowledgeDoc>> {
  return http.post("/documents", data) as Promise<ApiResponse<KnowledgeDoc>>
}

export function updateDocument(id: number, data: Partial<KnowledgeDoc>): Promise<ApiResponse<KnowledgeDoc>> {
  return http.put(`/documents/${id}`, data) as Promise<ApiResponse<KnowledgeDoc>>
}

export function deleteDocument(id: number): Promise<ApiResponse<null>> {
  return http.delete(`/documents/${id}`) as Promise<ApiResponse<null>>
}
