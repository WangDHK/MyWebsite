export interface LoginPayload {
  username: string
  password: string
}

export interface LoginResult {
  token: string
  tokenType: string
  expiresInSeconds: number
  username: string
}

export interface AuthMe {
  username: string
}
