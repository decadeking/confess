<script setup lang="ts">
import { ref, onMounted } from "vue"
import { useNoteStore } from "@/stores/note"
import { getNotes, createNote, updateNote, deleteNote } from "@/api/note"
import type { Note } from "@/types"
import { Plus, Trash2, Save } from "lucide-vue-next"

const noteStore = useNoteStore()
const showEditor = ref(false)
const editTitle = ref("")
const editContent = ref("")
const editId = ref<number | null>(null)

async function loadNotes() {
  try {
    const res = await getNotes()
    if (res.data) noteStore.setNotes(res.data)
  } catch {
    console.warn("笔记加载失败")
  }
}

function openNewNote() {
  editId.value = null
  editTitle.value = ""
  editContent.value = ""
  showEditor.value = true
  noteStore.selectNote(null)
}

function openNote(note: Note) {
  noteStore.selectNote(note)
  editId.value = note.id
  editTitle.value = note.title
  editContent.value = note.content
  showEditor.value = true
}

async function handleSave() {
  if (!editTitle.value.trim()) return
  try {
    if (editId.value) {
      await updateNote(editId.value, { title: editTitle.value, content: editContent.value })
    } else {
      await createNote({ title: editTitle.value, content: editContent.value })
    }
    await loadNotes()
    showEditor.value = false
  } catch {
    console.warn("保存失败")
  }
}

async function handleDelete(id: number) {
  try {
    await deleteNote(id)
    await loadNotes()
    noteStore.selectNote(null)
  } catch {
    console.warn("删除失败")
  }
}

onMounted(loadNotes)
</script>

<template>
  <div class="flex h-full">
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

    <div class="flex-1 overflow-y-auto bg-[var(--color-bg-surface)]">
      <template v-if="showEditor">
        <div class="flex items-center justify-between border-b px-6 py-3"
          style="border-color: var(--color-border-default)">
          <input
            v-model="editTitle"
            placeholder="笔记标题"
            class="flex-1 bg-transparent text-lg font-medium outline-none"
            style="color: var(--color-text-primary)"
          />
          <div class="flex items-center gap-2">
            <button
              v-if="editId"
              @click="handleDelete(editId)"
              class="flex h-8 w-8 items-center justify-center rounded-md transition-colors hover:bg-red-50"
              style="color: var(--color-state-error)">
              <Trash2 class="h-4 w-4" />
            </button>
            <button
              @click="handleSave"
              class="flex h-8 items-center gap-1.5 rounded-md px-3 text-sm transition-colors"
              style="background: var(--color-accent-primary); color: white">
              <Save class="h-3.5 w-3.5" />
              保存
            </button>
          </div>
        </div>
        <textarea
          v-model="editContent"
          placeholder="在这里写下你的学习笔记..."
          class="h-3/5 w-full resize-none bg-transparent px-6 py-4 text-sm leading-relaxed outline-none"
          style="color: var(--color-text-primary)"
        />
      </template>

      <div v-else class="flex h-full items-center justify-center text-sm"
        style="color: var(--color-text-muted)">
        选择或新建一篇笔记开始编辑
      </div>
    </div>
  </div>
</template>
