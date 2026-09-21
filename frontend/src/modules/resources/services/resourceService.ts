import http from '@/services/http'
import type { ResourceItem } from '@/modules/resources/types/resource'

export async function fetchResources(): Promise<ResourceItem[]> {
  const { data } = await http.get<ResourceItem[]>('/resources')
  return data
}
