export type PublishStatus = 'ACTIVE' | 'INACTIVE'

export interface ShareItem {
  id: number
  title: string
  summary: string | null
  url: string | null
  source: string | null
  sort: number
  status: PublishStatus
  createdAt: string
  updatedAt: string
}

export interface ShareWritePayload {
  title: string
  summary: string | null
  url: string | null
  source: string | null
  sort: number
}
