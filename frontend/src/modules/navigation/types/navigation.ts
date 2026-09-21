export type PublishStatus = 'ACTIVE' | 'INACTIVE'

export interface NavigationLink {
  id: number
  name: string
  description: string | null
  url: string
  icon: string | null
  categoryId: number
  sort: number
  status: PublishStatus
}

export interface NavigationCategory {
  id: number
  name: string
  sort: number
  status: PublishStatus
  links: NavigationLink[]
}

export interface NavigationTree {
  categories: NavigationCategory[]
}

export interface NavigationWritePayload {
  name: string
  description: string | null
  url: string
  icon: string | null
  categoryId: number
  sort: number
}

export interface NavCategoryItem {
  id: number
  name: string
  sort: number
  status: PublishStatus
}

export interface NavCategoryWritePayload {
  name: string
  sort: number
}

export interface NavigationTrashLink {
  id: number
  name: string
  description: string | null
  url: string
  icon: string | null
  categoryId: number
  categoryName: string
  categoryStatus: PublishStatus
  sort: number
  status: PublishStatus
}
