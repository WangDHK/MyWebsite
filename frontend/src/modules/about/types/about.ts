export type DeskVisibility = 'PUBLIC' | 'PRIVATE'

export interface AboutProfile {
  id: number
  displayName: string
  headline: string | null
  bio: string | null
  githubUrl: string | null
  email: string | null
  deskVisibility: DeskVisibility
  workStartDate: string | null
  createdAt: string
  updatedAt: string
}

export interface AboutWritePayload {
  displayName: string
  headline: string | null
  bio: string | null
  githubUrl: string | null
  email: string | null
  deskVisibility: DeskVisibility
  workStartDate: string | null
}
