import http from '@/services/http'
import type {
  NavigationLink,
  NavigationTree,
  NavigationWritePayload,
} from '@/modules/navigation/types/navigation'

export async function fetchNavigationTree(): Promise<NavigationTree> {
  const { data } = await http.get<NavigationTree>('/navigation')
  return data
}

export async function fetchNavigationLink(id: number): Promise<NavigationLink> {
  const { data } = await http.get<NavigationLink>(`/navigation/${id}`)
  return data
}

export async function createNavigationLink(
  payload: NavigationWritePayload,
): Promise<NavigationLink> {
  const { data } = await http.post<NavigationLink>('/navigation', payload)
  return data
}

export async function updateNavigationLink(
  id: number,
  payload: NavigationWritePayload,
): Promise<NavigationLink> {
  const { data } = await http.put<NavigationLink>(`/navigation/${id}`, payload)
  return data
}

export async function deleteNavigationLink(id: number): Promise<void> {
  await http.delete(`/navigation/${id}`)
}
