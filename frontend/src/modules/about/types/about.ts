export interface AboutProfile {
  id: number
  displayName: string
  headline: string | null
  bio: string | null
  githubUrl: string | null
  email: string | null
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
  workStartDate: string | null
}
