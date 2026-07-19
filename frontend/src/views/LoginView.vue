<script setup lang="ts">
import { ref, reactive } from "vue"
import { useRouter } from "vue-router"
import { useAuthStore } from "@/stores/auth"
import { ElMessage } from "element-plus"
import { Loader2 } from "lucide-vue-next"

const router = useRouter()
const authStore = useAuthStore()

const mode = ref<"login" | "register">("login")
const loading = ref(false)
const form = reactive({
  username: "",
  password: "",
  password2: "",
  nickname: "",
})

async function handleSubmit() {
  if (!form.username.trim() || !form.password.trim()) {
    ElMessage.warning("请输入用户名和密码")
    return
  }

  if (mode.value === "register") {
    if (form.password !== form.password2) {
      ElMessage.warning("两次密码不一致")
      return
    }
    if (form.password.length < 6) {
      ElMessage.warning("密码至少 6 位")
      return
    }
  }

  loading.value = true
  try {
    if (mode.value === "login") {
      await authStore.login(form.username, form.password)
      ElMessage.success("登录成功")
      router.push("/chat")
    } else {
      await authStore.register(form.username, form.password, form.nickname)
      ElMessage.success("注册成功，请登录")
      mode.value = "login"
      form.password = ""
      form.password2 = ""
    }
  } catch (err: unknown) {
    const e = err as { response?: { data?: { message?: string } } }
    ElMessage.error(e.response?.data?.message || "操作失败")
  } finally {
    loading.value = false
  }
}

function switchMode() {
  mode.value = mode.value === "login" ? "register" : "login"
  form.password = ""
  form.password2 = ""
}
</script>

<template>
  <div class="flex min-h-screen items-center justify-center bg-[var(--color-bg-base)] px-4">
    <div
      class="w-full max-w-sm rounded-xl border bg-[var(--color-bg-surface)] p-8 shadow-sm"
      style="border-color: var(--color-border-default)"
    >
      <!-- Logo / 标题 -->
      <div class="mb-6 text-center">
        <div
          class="mx-auto mb-3 flex h-12 w-12 items-center justify-center rounded-full"
          style="background: var(--color-accent-primary); color: white"
        >
          <span class="text-lg font-bold">小意</span>
        </div>
        <h1 class="text-lg font-semibold" style="color: var(--color-text-primary)">
          {{ mode === "login" ? "登录到小意" : "注册新账号" }}
        </h1>
        <p class="mt-1 text-xs" style="color: var(--color-text-muted)">
          个人学习知识库智能助手
        </p>
      </div>

      <!-- 表单 -->
      <form @submit.prevent="handleSubmit" class="space-y-3">
        <div>
          <label class="mb-1 block text-xs font-medium" style="color: var(--color-text-muted)">
            用户名
          </label>
          <input
            v-model="form.username"
            type="text"
            placeholder="请输入用户名"
            class="w-full rounded-md border bg-[var(--color-bg-base)] px-3 py-2 text-sm outline-none transition-colors focus:border-[var(--color-accent-primary)]"
            style="border-color: var(--color-border-default); color: var(--color-text-primary)"
          />
        </div>

        <div>
          <label class="mb-1 block text-xs font-medium" style="color: var(--color-text-muted)">
            密码
          </label>
          <input
            v-model="form.password"
            type="password"
            placeholder="请输入密码"
            class="w-full rounded-md border bg-[var(--color-bg-base)] px-3 py-2 text-sm outline-none transition-colors focus:border-[var(--color-accent-primary)]"
            style="border-color: var(--color-border-default); color: var(--color-text-primary)"
          />
        </div>

        <template v-if="mode === 'register'">
          <div>
            <label class="mb-1 block text-xs font-medium" style="color: var(--color-text-muted)">
              确认密码
            </label>
            <input
              v-model="form.password2"
              type="password"
              placeholder="再次输入密码"
              class="w-full rounded-md border bg-[var(--color-bg-base)] px-3 py-2 text-sm outline-none transition-colors focus:border-[var(--color-accent-primary)]"
              style="border-color: var(--color-border-default); color: var(--color-text-primary)"
            />
          </div>
          <div>
            <label class="mb-1 block text-xs font-medium" style="color: var(--color-text-muted)">
              昵称（可选）
            </label>
            <input
              v-model="form.nickname"
              type="text"
              placeholder="用于展示"
              class="w-full rounded-md border bg-[var(--color-bg-base)] px-3 py-2 text-sm outline-none transition-colors focus:border-[var(--color-accent-primary)]"
              style="border-color: var(--color-border-default); color: var(--color-text-primary)"
            />
          </div>
        </template>

        <button
          type="submit"
          :disabled="loading"
          class="flex w-full items-center justify-center gap-2 rounded-md py-2.5 text-sm font-medium transition-colors disabled:opacity-60 hover:opacity-90"
          style="background: #2563eb; color: #ffffff; border: 1px solid #1d4ed8;"
        >
          <Loader2 v-if="loading" class="h-3.5 w-3.5 animate-spin" />
          {{ mode === "login" ? "登录" : "注册" }}
        </button>
      </form>

      <div class="mt-4 text-center text-xs" style="color: var(--color-text-muted)">
        <span>{{ mode === "login" ? "还没有账号？" : "已有账号？" }}</span>
        <button
          @click="switchMode"
          class="ml-1 font-medium transition-colors hover:underline"
          style="color: var(--color-accent-primary)"
        >
          {{ mode === "login" ? "去注册" : "去登录" }}
        </button>
      </div>
    </div>
  </div>
</template>
