import http from '@/services/http'
import type { NoteItem, NoteWritePayload } from '@/modules/notes/types/note'

export async function fetchNotes(): Promise<NoteItem[]> {
  const { data } = await http.get<NoteItem[]>('/notes')
  return data
}

export async function fetchNote(id: number): Promise<NoteItem> {
  const { data } = await http.get<NoteItem>(`/notes/${id}`)
  return data
}

export async function fetchNoteBySlug(slug: string): Promise<NoteItem> {
  const { data } = await http.get<NoteItem>(`/notes/by-slug/${encodeURIComponent(slug)}`)
  return data
}

export async function createNote(payload: NoteWritePayload): Promise<NoteItem> {
  const { data } = await http.post<NoteItem>('/notes', payload)
  return data
}

export async function updateNote(id: number, payload: NoteWritePayload): Promise<NoteItem> {
  const { data } = await http.put<NoteItem>(`/notes/${id}`, payload)
  return data
}

export async function deleteNote(id: number): Promise<void> {
  await http.delete(`/notes/${id}`)
}

export async function fetchTrashedNotes(): Promise<NoteItem[]> {
  const { data } = await http.get<NoteItem[]>('/notes/trash')
  return data
}

export async function restoreNote(id: number): Promise<NoteItem> {
  const { data } = await http.post<NoteItem>(`/notes/${id}/restore`)
  return data
}
