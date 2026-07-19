<script setup lang="ts">
import { ref, onMounted, reactive } from "vue"
import { getSettings, updateSettings } from "@/api/settings"
import type { UserSettings } from "@/types"
import { Save, Loader2, Key, Cpu, Database } from "lucide-vue-next"
import { ElMessage } from "element-plus"

const loading = ref(false)
const saving = ref(false)
const form = reactive<UserSettings>({
  llmApiKey: "",
  llmBaseUrl: "https://api.deepseek.com",
  chatModel: "deepseek-chat",
  embeddingModel: "text-embedding-3-small",
  ragTopK: 5,
  temperature: 0.3,
})

const modelOptions = [
  { label: "DeepSeek Chat", value: "deepseek-chat" },
  { label: "DeepSeek Reasoner (R1)", value: "deepseek-reasoner" },
  { label: "DeepSeek V4 Pro", value: "deepseek-v4-pro" },
  { label: "DeepSeek V4 Flash", value: "deepseek-v4-flash" },
  { label: "GPT-4o-mini (OpenAI)", value: "gpt-4o-mini" },
  { label: "GPT-4o (OpenAI)", value: "gpt-4o" },
  { label: "自定义", value: "__custom__" },
]

// 是否处于自定义模式
const isCustomModel = ref(false)
const customModelInput = ref("")

// 切换模型时同步自定义状态
function onModelChange(val: string) {
  if (val === "__custom__") {
    isCustomModel.value = true
    // 如果之前已经有自定义值，保留；否则空着等用户输入
    if (form.chatModel && !modelOptions.some((o) => o.value === form.chatModel)) {
      customModelInput.value = form.chatModel
    } else {
      customModelInput.value = ""
    }
  } else {
    isCustomModel.value = false
    form.chatModel = val
  }
}

// 自定义输入实时同步到 form.chatModel
function onCustomInput(val: string) {
  form.chatModel = val
}

const embeddingOptions = [
  { label: "text-embedding-3-small", value: "text-embedding-3-small" },
  { label: "text-embedding-3-large", value: "text-embedding-3-large" },
  { label: "text-embedding-ada-002", value: "text-embedding-ada-002" },
  { label: "自定义", value: "__custom__" },
]

const isCustomEmbedding = ref(false)
const customEmbeddingInput = ref("")

function onEmbeddingChange(val: string) {
  if (val === "__custom__") {
    isCustomEmbedding.value = true
    if (form.embeddingModel && !embeddingOptions.some((o) => o.value === form.embeddingModel)) {
      customEmbeddingInput.value = form.embeddingModel
    } else {
      customEmbeddingInput.value = ""
    }
  } else {
    isCustomEmbedding.value = false
    form.embeddingModel = val
  }
}

function onCustomEmbeddingInput(val: string) {
  form.embeddingModel = val
}

async function load() {
  loading.value = true
  try {
    const res = await getSettings()
    if (res.data) {
      Object.assign(form, res.data)
      // 检测是否为自定义模型（不在预设选项里）
      if (form.chatModel && !modelOptions.some((o) => o.value === form.chatModel)) {
        isCustomModel.value = true
        customModelInput.value = form.chatModel
      }
      if (form.embeddingModel && !embeddingOptions.some((o) => o.value === form.embeddingModel)) {
        isCustomEmbedding.value = true
        customEmbeddingInput.value = form.embeddingModel
      }
    }
  } catch {
    ElMessage.warning("设置加载失败")
  } finally {
    loading.value = false
  }
}

async function handleSave() {
  saving.value = true
  try {
    await updateSettings(form)
    ElMessage.success("设置已保存，已同步到 FastAPI 推理服务")
  } catch {
    ElMessage.error("保存失败")
  } finally {
    saving.value = false
  }
}

onMounted(load)
</script>

<template>
  <div class="h-full overflow-y-auto bg-[var(--color-bg-base)]">
    <div class="mx-auto max-w-2xl px-6 py-8">
      <!-- 页面标题 -->
      <div class="mb-6">
        <h1 class="text-xl font-semibold" style="color: var(--color-text-primary)">设置</h1>
        <p class="mt-1 text-xs" style="color: var(--color-text-muted)">
          配置 API Key、模型选择与 RAG 参数，无需修改配置文件
        </p>
      </div>

      <div v-if="loading" class="flex items-center justify-center py-12">
        <Loader2 class="h-5 w-5 animate-spin" style="color: var(--color-text-muted)" />
      </div>

      <div v-else class="space-y-6">
        <!-- API Key 区 -->
        <section class="rounded-lg border bg-[var(--color-bg-surface)] p-5"
          style="border-color: var(--color-border-default)">
          <div class="mb-3 flex items-center gap-2">
            <Key class="h-4 w-4" style="color: var(--color-accent-primary)" />
            <h2 class="text-sm font-medium" style="color: var(--color-text-primary)">API Key</h2>
          </div>
          <div class="space-y-3">
            <div>
              <label class="mb-1 block text-xs" style="color: var(--color-text-muted)">LLM API Key</label>
              <input
                v-model="form.llmApiKey"
                type="password"
                placeholder="sk-..."
                class="w-full rounded-md border bg-[var(--color-bg-base)] px-3 py-2 text-sm outline-none focus:border-[var(--color-accent-primary)]"
                style="border-color: var(--color-border-default); color: var(--color-text-primary)"
              />
              <p class="mt-1 text-[11px]" style="color: var(--color-text-muted)">
                留空则使用 FastAPI 服务端 .env 中的默认 Key
              </p>
            </div>
            <div>
              <label class="mb-1 block text-xs" style="color: var(--color-text-muted)">LLM Base URL</label>
              <input
                v-model="form.llmBaseUrl"
                type="text"
                placeholder="https://api.deepseek.com"
                class="w-full rounded-md border bg-[var(--color-bg-base)] px-3 py-2 text-sm outline-none focus:border-[var(--color-accent-primary)]"
                style="border-color: var(--color-border-default); color: var(--color-text-primary)"
              />
            </div>
          </div>
        </section>

        <!-- 模型选择区 -->
        <section class="rounded-lg border bg-[var(--color-bg-surface)] p-5"
          style="border-color: var(--color-border-default)">
          <div class="mb-3 flex items-center gap-2">
            <Cpu class="h-4 w-4" style="color: var(--color-accent-primary)" />
            <h2 class="text-sm font-medium" style="color: var(--color-text-primary)">模型选择</h2>
          </div>
          <div class="space-y-3">
            <div>
              <label class="mb-1 block text-xs" style="color: var(--color-text-muted)">聊天模型</label>
              <select
                :value="isCustomModel ? '__custom__' : form.chatModel"
                @change="onModelChange(($event.target as HTMLSelectElement).value)"
                class="w-full rounded-md border bg-[var(--color-bg-base)] px-3 py-2 text-sm outline-none focus:border-[var(--color-accent-primary)]"
                style="border-color: var(--color-border-default); color: var(--color-text-primary)"
              >
                <option v-for="opt in modelOptions" :key="opt.value" :value="opt.value">
                  {{ opt.label }}
                </option>
              </select>
              <input
                v-if="isCustomModel"
                :value="customModelInput"
                @input="onCustomInput(($event.target as HTMLInputElement).value)"
                type="text"
                placeholder="输入自定义模型名，如 deepseek-v4-pro"
                class="mt-2 w-full rounded-md border bg-[var(--color-bg-base)] px-3 py-2 text-sm outline-none focus:border-[var(--color-accent-primary)]"
                style="border-color: var(--color-accent-primary); color: var(--color-text-primary)"
              />
              <p class="mt-1 text-[11px]" style="color: var(--color-text-muted)">
                选择预设模型或选"自定义"输入任意模型名
              </p>
            </div>
            <div>
              <label class="mb-1 block text-xs" style="color: var(--color-text-muted)">Embedding 模型</label>
              <select
                :value="isCustomEmbedding ? '__custom__' : form.embeddingModel"
                @change="onEmbeddingChange(($event.target as HTMLSelectElement).value)"
                class="w-full rounded-md border bg-[var(--color-bg-base)] px-3 py-2 text-sm outline-none focus:border-[var(--color-accent-primary)]"
                style="border-color: var(--color-border-default); color: var(--color-text-primary)"
              >
                <option v-for="opt in embeddingOptions" :key="opt.value" :value="opt.value">
                  {{ opt.label }}
                </option>
              </select>
              <input
                v-if="isCustomEmbedding"
                :value="customEmbeddingInput"
                @input="onCustomEmbeddingInput(($event.target as HTMLInputElement).value)"
                type="text"
                placeholder="输入自定义 Embedding 模型名"
                class="mt-2 w-full rounded-md border bg-[var(--color-bg-base)] px-3 py-2 text-sm outline-none focus:border-[var(--color-accent-primary)]"
                style="border-color: var(--color-accent-primary); color: var(--color-text-primary)"
              />
            </div>
          </div>
        </section>

        <!-- RAG 参数区 -->
        <section class="rounded-lg border bg-[var(--color-bg-surface)] p-5"
          style="border-color: var(--color-border-default)">
          <div class="mb-3 flex items-center gap-2">
            <Database class="h-4 w-4" style="color: var(--color-accent-primary)" />
            <h2 class="text-sm font-medium" style="color: var(--color-text-primary)">RAG 参数</h2>
          </div>
          <div class="grid grid-cols-2 gap-3">
            <div>
              <label class="mb-1 block text-xs" style="color: var(--color-text-muted)">RAG Top-K</label>
              <input
                v-model.number="form.ragTopK"
                type="number"
                min="1"
                max="20"
                class="w-full rounded-md border bg-[var(--color-bg-base)] px-3 py-2 text-sm outline-none focus:border-[var(--color-accent-primary)]"
                style="border-color: var(--color-border-default); color: var(--color-text-primary)"
              />
            </div>
            <div>
              <label class="mb-1 block text-xs" style="color: var(--color-text-muted)">Temperature</label>
              <input
                v-model.number="form.temperature"
                type="number"
                min="0"
                max="2"
                step="0.1"
                class="w-full rounded-md border bg-[var(--color-bg-base)] px-3 py-2 text-sm outline-none focus:border-[var(--color-accent-primary)]"
                style="border-color: var(--color-border-default); color: var(--color-text-primary)"
              />
            </div>
          </div>
        </section>

        <!-- 保存按钮 -->
        <div class="flex justify-end">
          <button
            @click="handleSave"
            :disabled="saving"
            class="flex h-9 items-center gap-1.5 rounded-md px-4 text-sm font-medium transition-colors disabled:opacity-60"
            style="background: var(--color-accent-primary); color: white"
          >
            <Loader2 v-if="saving" class="h-3.5 w-3.5 animate-spin" />
            <Save v-else class="h-3.5 w-3.5" />
            保存设置
          </button>
        </div>
      </div>
    </div>
  </div>
</template>
