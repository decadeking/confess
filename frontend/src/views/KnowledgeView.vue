<script setup lang="ts">
import { ref, onMounted, computed } from "vue"
import { getDocuments, getCategories, createDocument, updateDocument, deleteDocument } from "@/api/document"
import type { KnowledgeDoc } from "@/types"
import { Plus, Trash2, Save, Folder, FileText, Loader2, Search } from "lucide-vue-next"
import { ElMessage } from "element-plus"

const docs = ref<KnowledgeDoc[]>([])
const categories = ref<string[]>([])
const selectedCategory = ref<string>("")
const keyword = ref("")
const showEditor = ref(false)
const editId = ref<number | null>(null)
const editTitle = ref("")
const editContent = ref("")
const editCategory = ref("")
const editTags = ref("")
const saving = ref(false)
const loading = ref(false)

const filteredDocs = computed(() => {
  let list = docs.value
  if (selectedCategory.value) {
    list = list.filter((d) => d.category === selectedCategory.value)
  }
  if (keyword.value.trim()) {
    const kw = keyword.value.toLowerCase()
    list = list.filter((d) =>
      (d.title || "").toLowerCase().includes(kw) ||
      (d.content || "").toLowerCase().includes(kw) ||
      (d.tags || "").toLowerCase().includes(kw),
    )
  }
  return list
})

async function load() {
  loading.value = true
  try {
    const [docsRes, catRes] = await Promise.all([getDocuments(), getCategories()])
    if (docsRes.data) docs.value = docsRes.data
    if (catRes.data) categories.value = catRes.data
  } catch {
    ElMessage.warning("知识库加载失败")
  } finally {
    loading.value = false
  }
}

function openNew() {
  editId.value = null
  editTitle.value = ""
  editContent.value = ""
  editCategory.value = selectedCategory.value || ""
  editTags.value = ""
  showEditor.value = true
}

function openEdit(doc: KnowledgeDoc) {
  editId.value = doc.id
  editTitle.value = doc.title
  editContent.value = doc.content
  editCategory.value = doc.category || ""
  editTags.value = doc.tags || ""
  showEditor.value = true
}

async function handleSave() {
  if (!editTitle.value.trim()) {
    ElMessage.warning("请输入标题")
    return
  }
  saving.value = true
  try {
    if (editId.value) {
      await updateDocument(editId.value, {
        title: editTitle.value,
        content: editContent.value,
        category: editCategory.value,
        tags: editTags.value,
      })
      ElMessage.success("文档已更新，已同步到向量库")
    } else {
      await createDocument({
        title: editTitle.value,
        content: editContent.value,
        category: editCategory.value,
        tags: editTags.value,
      })
      ElMessage.success("文档已创建，已同步到向量库")
    }
    showEditor.value = false
    await load()
  } catch {
    ElMessage.error("保存失败")
  } finally {
    saving.value = false
  }
}

async function handleDelete(id: number) {
  try {
    await deleteDocument(id)
    ElMessage.success("已删除")
    await load()
  } catch {
    ElMessage.error("删除失败")
  }
}

onMounted(load)
</script>

<template>
  <div class="flex h-full">
    <!-- 左侧分类树 -->
    <div class="w-56 border-r overflow-y-auto" style="border-color: var(--color-border-default)">
      <div class="flex items-center justify-between border-b px-4 py-3"
        style="border-color: var(--color-border-default)">
        <span class="text-sm font-medium" style="color: var(--color-text-primary)">知识库</span>
        <button @click="openNew"
          class="flex h-7 w-7 items-center justify-center rounded-md transition-colors hover:bg-slate-50"
          style="color: var(--color-accent-primary)">
          <Plus class="h-4 w-4" />
        </button>
      </div>

      <!-- 全部分类 -->
      <div @click="selectedCategory = ''"
        class="flex cursor-pointer items-center gap-2 border-b px-4 py-2.5 text-sm transition-colors hover:bg-slate-50"
        :class="{ 'bg-blue-50': selectedCategory === '' }"
        :style="selectedCategory === '' ? { color: 'var(--color-accent-primary)' } : { color: 'var(--color-text-primary)', borderColor: 'var(--color-border-default)' }">
        <Folder class="h-3.5 w-3.5" />
        全部
        <span class="ml-auto text-xs" style="color: var(--color-text-muted)">{{ docs.length }}</span>
      </div>

      <!-- 分类列表 -->
      <div v-for="cat in categories" :key="cat"
        @click="selectedCategory = cat"
        class="flex cursor-pointer items-center gap-2 border-b px-4 py-2.5 text-sm transition-colors hover:bg-slate-50"
        :class="{ 'bg-blue-50': selectedCategory === cat }"
        :style="selectedCategory === cat ? { color: 'var(--color-accent-primary)' } : { color: 'var(--color-text-primary)', borderColor: 'var(--color-border-default)' }">
        <Folder class="h-3.5 w-3.5" />
        {{ cat }}
        <span class="ml-auto text-xs" style="color: var(--color-text-muted)">
          {{ docs.filter((d) => d.category === cat).length }}
        </span>
      </div>
    </div>

    <!-- 右侧列表 / 编辑器 -->
    <div class="flex-1 overflow-hidden bg-[var(--color-bg-surface)]">
      <template v-if="showEditor">
        <!-- 编辑器顶部 -->
        <div class="flex items-center justify-between border-b px-6 py-3"
          style="border-color: var(--color-border-default)">
          <input v-model="editTitle" placeholder="文档标题"
            class="flex-1 bg-transparent text-lg font-medium outline-none"
            style="color: var(--color-text-primary)" />
          <div class="flex items-center gap-2">
            <button v-if="editId" @click="handleDelete(editId)"
              class="flex h-8 w-8 items-center justify-center rounded-md transition-colors hover:bg-red-50"
              style="color: var(--color-state-error)">
              <Trash2 class="h-4 w-4" />
            </button>
            <button @click="handleSave" :disabled="saving"
              class="flex h-8 items-center gap-1.5 rounded-md px-3 text-sm transition-colors disabled:opacity-60"
              style="background: var(--color-accent-primary); color: white">
              <Loader2 v-if="saving" class="h-3.5 w-3.5 animate-spin" />
              <Save v-else class="h-3.5 w-3.5" />
              保存
            </button>
          </div>
        </div>

        <!-- 分类 + 标签 -->
        <div class="flex gap-3 border-b px-6 py-2.5" style="border-color: var(--color-border-default)">
          <div class="flex-1">
            <input v-model="editCategory" placeholder="分类（如：英语、AI智能体开发）"
              class="w-full rounded-md border bg-[var(--color-bg-base)] px-3 py-1.5 text-xs outline-none focus:border-[var(--color-accent-primary)]"
              style="border-color: var(--color-border-default); color: var(--color-text-primary)" />
          </div>
          <div class="flex-1">
            <input v-model="editTags" placeholder="标签（逗号分隔）"
              class="w-full rounded-md border bg-[var(--color-bg-base)] px-3 py-1.5 text-xs outline-none focus:border-[var(--color-accent-primary)]"
              style="border-color: var(--color-border-default); color: var(--color-text-primary)" />
          </div>
        </div>

        <textarea v-model="editContent" placeholder="文档正文内容..."
          class="h-[calc(100%-118px)] w-full resize-none bg-transparent px-6 py-4 text-sm leading-relaxed outline-none"
          style="color: var(--color-text-primary)" />
      </template>

      <!-- 文档列表 -->
      <template v-else>
        <!-- 搜索栏 -->
        <div class="flex items-center gap-2 border-b px-6 py-3"
          style="border-color: var(--color-border-default)">
          <div class="relative flex-1">
            <Search class="absolute left-2.5 top-1/2 h-3.5 w-3.5 -translate-y-1/2"
              style="color: var(--color-text-muted)" />
            <input v-model="keyword" type="text" placeholder="搜索标题、内容、标签..."
              class="w-full rounded-md border bg-[var(--color-bg-base)] py-1.5 pl-8 pr-3 text-xs outline-none focus:border-[var(--color-accent-primary)]"
              style="border-color: var(--color-border-default); color: var(--color-text-primary)" />
          </div>
          <span class="text-xs" style="color: var(--color-text-muted)">
            共 {{ filteredDocs.length }} 条
          </span>
        </div>

        <div v-if="loading" class="flex items-center justify-center py-12">
          <Loader2 class="h-5 w-5 animate-spin" style="color: var(--color-text-muted)" />
        </div>

        <div v-else-if="filteredDocs.length === 0" class="flex flex-col items-center justify-center py-16"
          style="color: var(--color-text-muted)">
          <FileText class="mb-2 h-8 w-8 opacity-40" />
          <span class="text-xs">暂无文档，点击左上角 + 添加</span>
        </div>

        <div v-else class="overflow-y-auto p-4" style="height: calc(100% - 53px)">
          <div v-for="doc in filteredDocs" :key="doc.id"
            @click="openEdit(doc)"
            class="mb-2 cursor-pointer rounded-md border p-4 transition-colors hover:bg-slate-50"
            style="border-color: var(--color-border-default)">
            <div class="flex items-start justify-between">
              <div class="flex-1">
                <h3 class="text-sm font-medium" style="color: var(--color-text-primary)">
                  {{ doc.title || "无标题" }}
                </h3>
                <p class="mt-1 line-clamp-2 text-xs leading-relaxed" style="color: var(--color-text-muted)">
                  {{ doc.content }}
                </p>
                <div class="mt-2 flex flex-wrap items-center gap-1.5">
                  <span v-if="doc.category"
                    class="rounded px-1.5 py-0.5 text-[10px]"
                    style="background: rgba(59,130,246,0.1); color: var(--color-accent-primary)">
                    {{ doc.category }}
                  </span>
                  <span v-for="(tag, i) in (doc.tags || '').split(',').filter(Boolean)" :key="i"
                    class="rounded px-1.5 py-0.5 text-[10px]"
                    style="background: rgba(100,116,139,0.1); color: var(--color-text-muted)">
                    {{ tag.trim() }}
                  </span>
                </div>
              </div>
              <button @click.stop="handleDelete(doc.id)"
                class="flex h-7 w-7 items-center justify-center rounded transition-colors hover:bg-red-50"
                style="color: var(--color-state-error)">
                <Trash2 class="h-3.5 w-3.5" />
              </button>
            </div>
          </div>
        </div>
      </template>
    </div>
  </div>
</template>
