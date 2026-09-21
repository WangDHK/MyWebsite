import http from '@/services/http'
import type { ShareItem } from '@/modules/share/types/share'

export async function fetchShares(): Promise<ShareItem[]> {
  const { data } = await http.get<ShareItem[]>('/shares')
  return data
}
