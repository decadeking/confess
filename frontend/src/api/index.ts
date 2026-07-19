import axios from "axios"

const http = axios.create({
  baseURL: "/api",
  timeout: 30000,
})

http.interceptors.request.use((config) => {
  const token = localStorage.getItem("xiaoYi_token")
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

http.interceptors.response.use(
  (response) => response.data,
  (error: unknown) => {
    if (error && typeof error === "object" && "response" in error) {
      const err = error as { response?: { status?: number; data?: { message?: string } }; message?: string }
      const status = err.response?.status
      const msg = err.response?.data?.message || err.message || "请求失败"
      console.error("[API Error]", status, msg)

      // 401/403：token 失效，清登录态并跳登录页
      if (status === 401 || status === 403) {
        localStorage.removeItem("xiaoYi_token")
        localStorage.removeItem("xiaoYi_user")
        localStorage.removeItem("xiaoYi_session_id")
        // 避免在登录页死循环
        if (!window.location.pathname.startsWith("/login")) {
          window.location.href = "/login"
        }
      }
    }
    return Promise.reject(error)
  }
)

export default http
