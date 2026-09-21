export type PublishStatus = 'ACTIVE' | 'INACTIVE'

export interface NoteItem {
  id: number
  title: string
  summary: string | null
  slug: string
  sort: number
  status: PublishStatus
  createdAt: string
  updatedAt: string
}

export interface NoteWritePayload {
  title: string
  summary: string | null
  slug: string
  sort: number
}
