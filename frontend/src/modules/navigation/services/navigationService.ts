import http from '@/services/http'
import type { NavigationTree } from '@/modules/navigation/types/navigation'

export async function fetchNavigationTree(): Promise<NavigationTree> {
  const { data } = await http.get<NavigationTree>('/navigation')
  return data
}
