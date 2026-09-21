import http from '@/services/http'
import type { ResourceItem, ResourceWritePayload } from '@/modules/resources/types/resource'

export async function fetchResources(): Promise<ResourceItem[]> {
  const { data } = await http.get<ResourceItem[]>('/resources')
  return data
}

export async function fetchResource(id: number): Promise<ResourceItem> {
  const { data } = await http.get<ResourceItem>(`/resources/${id}`)
  return data
}

export async function createResource(payload: ResourceWritePayload): Promise<ResourceItem> {
  const { data } = await http.post<ResourceItem>('/resources', payload)
  return data
}

export async function updateResource(
  id: number,
  payload: ResourceWritePayload,
): Promise<ResourceItem> {
  const { data } = await http.put<ResourceItem>(`/resources/${id}`, payload)
  return data
}

export async function deleteResource(id: number): Promise<void> {
  await http.delete(`/resources/${id}`)
}

export async function fetchTrashedResources(): Promise<ResourceItem[]> {
  const { data } = await http.get<ResourceItem[]>('/resources/trash')
  return data
}

export async function restoreResource(id: number): Promise<ResourceItem> {
  const { data } = await http.post<ResourceItem>(`/resources/${id}/restore`)
  return data
}
