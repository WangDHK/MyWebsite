export type PublishStatus = 'ACTIVE' | 'INACTIVE'

export interface ProjectItem {
  id: number
  title: string
  summary: string | null
  url: string | null
  repoUrl: string | null
  coverUrl: string | null
  sort: number
  status: PublishStatus
  createdAt: string
  updatedAt: string
}

export interface ProjectWritePayload {
  title: string
  summary: string | null
  url: string | null
  repoUrl: string | null
  coverUrl: string | null
  sort: number
}
