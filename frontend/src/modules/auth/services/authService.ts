import http from '@/services/http'
import type { AuthMe, LoginPayload, LoginResult } from '@/modules/auth/types/auth'

export async function login(payload: LoginPayload): Promise<LoginResult> {
  const { data } = await http.post<LoginResult>('/auth/login', payload)
  return data
}

export async function fetchMe(): Promise<AuthMe> {
  const { data } = await http.get<AuthMe>('/auth/me')
  return data
}
