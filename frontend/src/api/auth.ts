import http from "./index"
import type { ApiResponse } from "@/lib/utils"
import type { UserInfo } from "@/types"

export interface LoginParams {
  username: string
  password: string
}

export interface RegisterParams {
  username: string
  password: string
  nickname?: string
}

export function login(params: LoginParams): Promise<ApiResponse<{ token: string }>> {
  return http.post("/auth/login", params) as Promise<ApiResponse<{ token: string }>>
}

export function register(params: RegisterParams): Promise<ApiResponse<UserInfo>> {
  return http.post("/auth/register", params) as Promise<ApiResponse<UserInfo>>
}

/** 登出：把当前 token 加入 Redis 黑名单 */
export function logout(): Promise<ApiResponse<{ loggedOut: boolean }>> {
  return http.post("/auth/logout") as Promise<ApiResponse<{ loggedOut: boolean }>>
}
