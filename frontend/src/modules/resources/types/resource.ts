export type PublishStatus = 'ACTIVE' | 'INACTIVE'

export interface ResourceItem {
  id: number
  title: string
  summary: string | null
  url: string | null
  category: string | null
  sort: number
  status: PublishStatus
  createdAt: string
  updatedAt: string
}

export interface ResourceWritePayload {
  title: string
  summary: string | null
  url: string | null
  category: string | null
  sort: number
}
