import http from '@/services/http'
import type { ShareItem, ShareWritePayload } from '@/modules/share/types/share'

export async function fetchShares(): Promise<ShareItem[]> {
  const { data } = await http.get<ShareItem[]>('/shares')
  return data
}

export async function fetchShare(id: number): Promise<ShareItem> {
  const { data } = await http.get<ShareItem>(`/shares/${id}`)
  return data
}

export async function createShare(payload: ShareWritePayload): Promise<ShareItem> {
  const { data } = await http.post<ShareItem>('/shares', payload)
  return data
}

export async function updateShare(id: number, payload: ShareWritePayload): Promise<ShareItem> {
  const { data } = await http.put<ShareItem>(`/shares/${id}`, payload)
  return data
}

export async function deleteShare(id: number): Promise<void> {
  await http.delete(`/shares/${id}`)
}

export async function fetchTrashedShares(): Promise<ShareItem[]> {
  const { data } = await http.get<ShareItem[]>('/shares/trash')
  return data
}

export async function restoreShare(id: number): Promise<ShareItem> {
  const { data } = await http.post<ShareItem>(`/shares/${id}/restore`)
  return data
}
