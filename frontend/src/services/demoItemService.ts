import http from '@/services/http'
import type { DemoItem } from '@/types/demoItem'

export async function fetchDemoItems(): Promise<DemoItem[]> {
  const { data } = await http.get<DemoItem[]>('/demo-items')
  return data
}
