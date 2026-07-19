import { defineStore } from "pinia"
import { ref } from "vue"
import type { Note } from "@/types"

export const useNoteStore = defineStore("note", () => {
  const notes = ref<Note[]>([])
  const currentNote = ref<Note | null>(null)
  const isEditing = ref(false)

  function setNotes(list: Note[]) {
    notes.value = list
  }

  function selectNote(note: Note | null) {
    currentNote.value = note
    isEditing.value = false
  }

  return { notes, currentNote, isEditing, setNotes, selectNote }
})
