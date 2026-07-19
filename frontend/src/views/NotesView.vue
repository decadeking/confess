<script setup lang="ts">
import { ref, computed, onMounted } from "vue"
import { useNoteStore } from "@/stores/note"
import { getNotes, createNote, updateNote, deleteNote } from "@/api/note"
import type { Note } from "@/types"
import { renderMarkdown } from "@/lib/markdown"
import { Plus, Trash2, Save, Eye, Edit3, Loader2 } from "lucide-vue-next"
import { ElMessage } from "element-plus"

const noteStore = useNoteStore()
const showEditor = ref(false)
const editTitle = ref("")
const editContent = ref("")
const editId = ref<number | null>(null)
const editMode = ref<"edit" | "preview">("edit")
const saving = ref(false)

const renderedContent = computed(() => renderMarkdown(editContent.value))

async function loadNotes() {
  try {
    const res = await getNotes()
    if (res.data) noteStore.setNotes(res.data)
  } catch {
    ElMessage.warning("笔记加载失败")
  }
}

function openNewNote() {
  editId.value = null
  editTitle.value = ""
  editContent.value = ""
  editMode.value = "edit"
  showEditor.value = true
  noteStore.selectNote(null)
}

function openNote(note: Note) {
  noteStore.selectNote(note)
  editId.value = note.id
  editTitle.value = note.title
  editContent.value = note.content
  editMode.value = "edit"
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
      await updateNote(editId.value, { title: editTitle.value, content: editContent.value })
      ElMessage.success("笔记已更新，已同步到向量库")
    } else {
      await createNote({ title: editTitle.value, content: editContent.value })
      ElMessage.success("笔记已创建，已同步到向量库")
    }
    await loadNotes()
    showEditor.value = false
  } catch {
    ElMessage.error("保存失败")
  } finally {
    saving.value = false
  }
}

async function handleDelete(id: number) {
  try {
    await deleteNote(id)
    ElMessage.success("已删除")
    await loadNotes()
    noteStore.selectNote(null)
    showEditor.value = false
  } catch {
    ElMessage.error("删除失败")
  }
}

function insertSyntax(prefix: string, suffix: string = "") {
  // 简单的 Markdown 工具栏：在光标处插入语法
  const textarea = document.getElementById("note-textarea") as HTMLTextAreaElement | null
  if (!textarea) return
  const start = textarea.selectionStart
  const end = textarea.selectionEnd
  const selected = editContent.value.slice(start, end)
  const newText = editContent.value.slice(0, start) + prefix + selected + suffix + editContent.value.slice(end)
  editContent.value = newText
  // 还原光标
  requestAnimationFrame(() => {
    textarea.focus()
    textarea.selectionStart = start + prefix.length
    textarea.selectionEnd = end + prefix.length
  })
}

onMounted(loadNotes)
</script>

<template>
  <div class="flex h-full">
    <!-- 左侧笔记列表 -->
    <div class="w-64 border-r overflow-y-auto" style="border-color: var(--color-border-default)">
      <div class="flex items-center justify-between border-b px-4 py-3"
        style="border-color: var(--color-border-default)">
        <span class="text-sm font-medium" style="color: var(--color-text-primary)">我的笔记</span>
        <button
          @click="openNewNote"
          class="flex h-7 w-7 items-center justify-center rounded-md transition-colors hover:bg-slate-50"
          style="color: var(--color-accent-primary)">
          <Plus class="h-4 w-4" />
        </button>
      </div>

      <div v-if="noteStore.notes.length === 0" class="px-4 py-8 text-center text-xs"
        style="color: var(--color-text-muted)">
        暂无笔记，点击 + 新建
      </div>

      <div
        v-for="note in noteStore.notes"
        :key="note.id"
        @click="openNote(note)"
        class="cursor-pointer border-b px-4 py-3 transition-colors hover:bg-slate-50"
        style="border-color: var(--color-border-default)"
        :class="{ 'bg-blue-50': noteStore.currentNote?.id === note.id }"
      >
        <div class="text-sm font-medium overflow-hidden text-ellipsis whitespace-nowrap" style="color: var(--color-text-primary)">
          {{ note.title || "无标题" }}
        </div>
        <div class="mt-0.5 text-xs" style="color: var(--color-text-muted)">
          {{ note.updatedAt }}
        </div>
      </div>
    </div>

    <!-- 编辑/预览区 -->
    <div class="flex-1 overflow-hidden bg-[var(--color-bg-surface)]">
      <template v-if="showEditor">
        <!-- 顶部工具栏 -->
        <div class="flex items-center justify-between border-b px-6 py-3"
          style="border-color: var(--color-border-default)">
          <input
            v-model="editTitle"
            placeholder="笔记标题"
            class="flex-1 bg-transparent text-lg font-medium outline-none"
            style="color: var(--color-text-primary)"
          />
          <div class="flex items-center gap-2">
            <!-- 编辑/预览切换 -->
            <button
              @click="editMode = 'edit'"
              class="flex h-8 items-center gap-1.5 rounded-md px-3 text-xs transition-colors"
              :class="editMode === 'edit' ? 'bg-blue-50' : 'hover:bg-slate-50'"
              :style="editMode === 'edit' ? { color: 'var(--color-accent-primary)' } : { color: 'var(--color-text-muted)' }"
            >
              <Edit3 class="h-3.5 w-3.5" />
              编辑
            </button>
            <button
              @click="editMode = 'preview'"
              class="flex h-8 items-center gap-1.5 rounded-md px-3 text-xs transition-colors"
              :class="editMode === 'preview' ? 'bg-blue-50' : 'hover:bg-slate-50'"
              :style="editMode === 'preview' ? { color: 'var(--color-accent-primary)' } : { color: 'var(--color-text-muted)' }"
            >
              <Eye class="h-3.5 w-3.5" />
              预览
            </button>

            <div class="mx-1 h-4 w-px" style="background: var(--color-border-default)"></div>

            <button
              v-if="editId"
              @click="handleDelete(editId)"
              class="flex h-8 w-8 items-center justify-center rounded-md transition-colors hover:bg-red-50"
              style="color: var(--color-state-error)">
              <Trash2 class="h-4 w-4" />
            </button>
            <button
              @click="handleSave"
              :disabled="saving"
              class="flex h-8 items-center gap-1.5 rounded-md px-3 text-sm transition-colors disabled:opacity-60"
              style="background: var(--color-accent-primary); color: white">
              <Loader2 v-if="saving" class="h-3.5 w-3.5 animate-spin" />
              <Save v-else class="h-3.5 w-3.5" />
              保存
            </button>
          </div>
        </div>

        <!-- Markdown 工具栏 -->
        <div v-if="editMode === 'edit'" class="flex items-center gap-1 border-b px-6 py-1.5"
          style="border-color: var(--color-border-default)">
          <button @click="insertSyntax('# ')" class="rounded px-2 py-1 text-xs hover:bg-slate-50" style="color: var(--color-text-muted)">H1</button>
          <button @click="insertSyntax('## ')" class="rounded px-2 py-1 text-xs hover:bg-slate-50" style="color: var(--color-text-muted)">H2</button>
          <button @click="insertSyntax('### ')" class="rounded px-2 py-1 text-xs hover:bg-slate-50" style="color: var(--color-text-muted)">H3</button>
          <span class="mx-1 h-3 w-px" style="background: var(--color-border-default)"></span>
          <button @click="insertSyntax('**', '**')" class="rounded px-2 py-1 text-xs hover:bg-slate-50" style="color: var(--color-text-muted)">B</button>
          <button @click="insertSyntax('*', '*')" class="rounded px-2 py-1 text-xs italic hover:bg-slate-50" style="color: var(--color-text-muted)">I</button>
          <button @click="insertSyntax('~~', '~~')" class="rounded px-2 py-1 text-xs line-through hover:bg-slate-50" style="color: var(--color-text-muted)">S</button>
          <button @click="insertSyntax('`', '`')" class="rounded px-2 py-1 text-xs hover:bg-slate-50" style="color: var(--color-text-muted)">Code</button>
          <button @click="insertSyntax('- ')" class="rounded px-2 py-1 text-xs hover:bg-slate-50" style="color: var(--color-text-muted)">• List</button>
          <button @click="insertSyntax('> ')" class="rounded px-2 py-1 text-xs hover:bg-slate-50" style="color: var(--color-text-muted)">Quote</button>
        </div>

        <!-- 编辑模式 -->
        <textarea
          v-if="editMode === 'edit'"
          id="note-textarea"
          v-model="editContent"
          placeholder="在这里写下你的学习笔记，支持 Markdown 语法...&#10;&#10;# 标题&#10;**加粗** *斜体* `代码`&#10;- 列表项&#10;> 引用"
          class="h-[calc(100%-104px)] w-full resize-none bg-transparent px-6 py-4 text-sm leading-relaxed outline-none font-mono"
          style="color: var(--color-text-primary)"
        />

        <!-- 预览模式 -->
        <div v-else class="markdown-body h-[calc(100%-73px)] overflow-y-auto px-6 py-4" v-html="renderedContent"></div>
      </template>

      <div v-else class="flex h-full items-center justify-center text-sm"
        style="color: var(--color-text-muted)">
        选择或新建一篇笔记开始编辑
      </div>
    </div>
  </div>
</template>

<style scoped>
:deep(.markdown-body) .md-h1 { font-size: 1.5rem; font-weight: 600; margin: 1rem 0 0.5rem; }
:deep(.markdown-body) .md-h2 { font-size: 1.25rem; font-weight: 600; margin: 0.875rem 0 0.5rem; }
:deep(.markdown-body) .md-h3 { font-size: 1.125rem; font-weight: 600; margin: 0.75rem 0 0.5rem; }
:deep(.markdown-body) .md-h4 { font-size: 1rem; font-weight: 600; margin: 0.625rem 0 0.5rem; }
:deep(.markdown-body) .md-p { margin: 0.5rem 0; line-height: 1.7; }
:deep(.markdown-body) .md-pre {
  background: var(--color-bg-base);
  border: 1px solid var(--color-border-default);
  border-radius: 0.375rem;
  padding: 0.75rem 1rem;
  margin: 0.75rem 0;
  overflow-x: auto;
  font-family: "JetBrains Mono", "Fira Code", monospace;
  font-size: 0.8125rem;
}
:deep(.markdown-body) .md-code {
  background: var(--color-bg-base);
  border: 1px solid var(--color-border-default);
  border-radius: 0.25rem;
  padding: 0.0625rem 0.3125rem;
  font-family: "JetBrains Mono", "Fira Code", monospace;
  font-size: 0.85em;
}
:deep(.markdown-body) .md-quote {
  border-left: 3px solid var(--color-accent-primary);
  padding-left: 0.75rem;
  margin: 0.75rem 0;
  color: var(--color-text-muted);
  font-style: italic;
}
:deep(.markdown-body) .md-ul,
:deep(.markdown-body) .md-ol { margin: 0.5rem 0; padding-left: 1.5rem; }
:deep(.markdown-body) .md-ul { list-style: disc; }
:deep(.markdown-body) .md-ol { list-style: decimal; }
:deep(.markdown-body) .md-ul li,
:deep(.markdown-body) .md-ol li { margin: 0.25rem 0; line-height: 1.6; }
:deep(.markdown-body) .md-link { color: var(--color-accent-primary); text-decoration: underline; }
:deep(.markdown-body) .md-hr { border: none; border-top: 1px solid var(--color-border-default); margin: 1rem 0; }
</style>
