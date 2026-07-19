import { defineStore } from "pinia"
import { ref, computed } from "vue"
import { login as loginApi, register as registerApi, logout as logoutApi } from "@/api/auth"

const TOKEN_KEY = "xiaoYi_token"
const USER_KEY = "xiaoYi_user"

export const useAuthStore = defineStore("auth", () => {
  const token = ref<string>(localStorage.getItem(TOKEN_KEY) || "")
  const username = ref<string>(localStorage.getItem(USER_KEY) || "")
  const nickname = ref<string>(localStorage.getItem(USER_KEY) || "")

  const isLoggedIn = computed(() => !!token.value)

  async function login(usernameVal: string, password: string) {
    const res = await loginApi({ username: usernameVal, password })
    if (res.data?.token) {
      token.value = res.data.token
      username.value = usernameVal
      nickname.value = usernameVal
      localStorage.setItem(TOKEN_KEY, res.data.token)
      localStorage.setItem(USER_KEY, usernameVal)
    }
  }

  async function register(usernameVal: string, password: string, nicknameVal?: string) {
    const res = await registerApi({
      username: usernameVal,
      password,
      nickname: nicknameVal,
    })
    return res.data
  }

  /** 登出：通知后端把 token 加入黑名单，再清本地 */
  async function logout() {
    try {
      if (token.value) {
        await logoutApi()
      }
    } catch (e) {
      // 即使后端调用失败也清本地，保证前端可以重新登录
      console.warn("[Auth] logout api failed, clear local anyway", e)
    } finally {
      token.value = ""
      username.value = ""
      nickname.value = ""
      localStorage.removeItem(TOKEN_KEY)
      localStorage.removeItem(USER_KEY)
      localStorage.removeItem("xiaoYi_session_id")
    }
  }

  return { token, username, nickname, isLoggedIn, login, register, logout }
})
