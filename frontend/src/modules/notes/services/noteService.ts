import http from '@/services/http'
import type { NoteItem } from '@/modules/notes/types/note'

export async function fetchNotes(): Promise<NoteItem[]> {
  const { data } = await http.get<NoteItem[]>('/notes')
  return data
}
