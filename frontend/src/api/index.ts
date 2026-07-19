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
      const err = error as { response?: { data?: { message?: string } }; message?: string }
      const msg = err.response?.data?.message || err.message || "请求失败"
      console.error("[API Error]", msg)
    }
    return Promise.reject(error)
  }
)

export default http
