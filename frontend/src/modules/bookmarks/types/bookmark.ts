export type PublishStatus = 'ACTIVE' | 'INACTIVE'

export interface BookmarkItem {
  id: number
  title: string
  summary: string | null
  url: string
  category: string | null
  sort: number
  status: PublishStatus
  createdAt: string
  updatedAt: string
}

export interface BookmarkWritePayload {
  title: string
  summary: string | null
  url: string
  category: string | null
  sort: number
}
