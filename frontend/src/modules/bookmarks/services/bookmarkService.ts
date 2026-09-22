import http from '@/services/http'
import type { BookmarkItem, BookmarkWritePayload } from '@/modules/bookmarks/types/bookmark'

export async function fetchBookmarks(): Promise<BookmarkItem[]> {
  const { data } = await http.get<BookmarkItem[]>('/bookmarks')
  return data
}

export async function fetchBookmark(id: number): Promise<BookmarkItem> {
  const { data } = await http.get<BookmarkItem>(`/bookmarks/${id}`)
  return data
}

export async function createBookmark(payload: BookmarkWritePayload): Promise<BookmarkItem> {
  const { data } = await http.post<BookmarkItem>('/bookmarks', payload)
  return data
}

export async function updateBookmark(
  id: number,
  payload: BookmarkWritePayload,
): Promise<BookmarkItem> {
  const { data } = await http.put<BookmarkItem>(`/bookmarks/${id}`, payload)
  return data
}

export async function deleteBookmark(id: number): Promise<void> {
  await http.delete(`/bookmarks/${id}`)
}

export async function fetchTrashedBookmarks(): Promise<BookmarkItem[]> {
  const { data } = await http.get<BookmarkItem[]>('/bookmarks/trash')
  return data
}

export async function restoreBookmark(id: number): Promise<BookmarkItem> {
  const { data } = await http.post<BookmarkItem>(`/bookmarks/${id}/restore`)
  return data
}
