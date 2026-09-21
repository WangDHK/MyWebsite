import http from '@/services/http'
import type { ProjectItem } from '@/modules/projects/types/project'

export async function fetchProjects(): Promise<ProjectItem[]> {
  const { data } = await http.get<ProjectItem[]>('/projects')
  return data
}
