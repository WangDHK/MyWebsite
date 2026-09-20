export type DemoItemStatus = 'ACTIVE' | 'INACTIVE'

export interface DemoItem {
  id: number
  name: string
  description: string | null
  status: DemoItemStatus
  sort: number
  createdAt: string
  updatedAt: string
}
