import http from "./index"
import type { ApiResponse } from "@/lib/utils"
import type { Note } from "@/types"

export function getNotes(): Promise<ApiResponse<Note[]>> {
  return http.get("/notes") as Promise<ApiResponse<Note[]>>
}

export function createNote(data: Pick<Note, "title" | "content">): Promise<ApiResponse<Note>> {
  return http.post("/notes", data) as Promise<ApiResponse<Note>>
}

export function updateNote(id: number, data: Partial<Pick<Note, "title" | "content">>): Promise<ApiResponse<Note>> {
  return http.put(`/notes/${id}`, data) as Promise<ApiResponse<Note>>
}

export function deleteNote(id: number): Promise<ApiResponse<null>> {
  return http.delete(`/notes/${id}`) as Promise<ApiResponse<null>>
}
