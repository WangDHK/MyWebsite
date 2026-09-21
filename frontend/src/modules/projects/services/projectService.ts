import http from '@/services/http'
import type { ProjectItem, ProjectWritePayload } from '@/modules/projects/types/project'

export async function fetchProjects(): Promise<ProjectItem[]> {
  const { data } = await http.get<ProjectItem[]>('/projects')
  return data
}

export async function fetchProject(id: number): Promise<ProjectItem> {
  const { data } = await http.get<ProjectItem>(`/projects/${id}`)
  return data
}

export async function createProject(payload: ProjectWritePayload): Promise<ProjectItem> {
  const { data } = await http.post<ProjectItem>('/projects', payload)
  return data
}

export async function updateProject(
  id: number,
  payload: ProjectWritePayload,
): Promise<ProjectItem> {
  const { data } = await http.put<ProjectItem>(`/projects/${id}`, payload)
  return data
}

export async function deleteProject(id: number): Promise<void> {
  await http.delete(`/projects/${id}`)
}

export async function fetchTrashedProjects(): Promise<ProjectItem[]> {
  const { data } = await http.get<ProjectItem[]>('/projects/trash')
  return data
}

export async function restoreProject(id: number): Promise<ProjectItem> {
  const { data } = await http.post<ProjectItem>(`/projects/${id}/restore`)
  return data
}
