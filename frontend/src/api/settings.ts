import http from "./index"
import type { ApiResponse } from "@/lib/utils"
import type { UserSettings } from "@/types"

export function getSettings(): Promise<ApiResponse<UserSettings>> {
  return http.get("/settings") as Promise<ApiResponse<UserSettings>>
}

export function updateSettings(data: Partial<UserSettings>): Promise<ApiResponse<UserSettings>> {
  return http.put("/settings", data) as Promise<ApiResponse<UserSettings>>
}
