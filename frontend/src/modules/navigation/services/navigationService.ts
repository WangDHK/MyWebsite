import http from '@/services/http'
import type {
  NavCategoryItem,
  NavCategoryWritePayload,
  NavigationLink,
  NavigationTrashLink,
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

export async function fetchTrashedNavigationLinks(): Promise<NavigationTrashLink[]> {
  const { data } = await http.get<NavigationTrashLink[]>('/navigation/trash')
  return data
}

export async function restoreNavigationLink(id: number): Promise<NavigationLink> {
  const { data } = await http.post<NavigationLink>(`/navigation/${id}/restore`)
  return data
}

export async function fetchNavCategories(): Promise<NavCategoryItem[]> {
  const { data } = await http.get<NavCategoryItem[]>('/nav-categories')
  return data
}

export async function createNavCategory(
  payload: NavCategoryWritePayload,
): Promise<NavCategoryItem> {
  const { data } = await http.post<NavCategoryItem>('/nav-categories', payload)
  return data
}

export async function updateNavCategory(
  id: number,
  payload: NavCategoryWritePayload,
): Promise<NavCategoryItem> {
  const { data } = await http.put<NavCategoryItem>(`/nav-categories/${id}`, payload)
  return data
}

export async function deleteNavCategory(id: number): Promise<void> {
  await http.delete(`/nav-categories/${id}`)
}

export async function fetchTrashedNavCategories(): Promise<NavCategoryItem[]> {
  const { data } = await http.get<NavCategoryItem[]>('/nav-categories/trash')
  return data
}

export async function restoreNavCategory(id: number): Promise<NavCategoryItem> {
  const { data } = await http.post<NavCategoryItem>(`/nav-categories/${id}/restore`)
  return data
}
