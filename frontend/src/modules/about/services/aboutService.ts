import http from '@/services/http'
import type { AboutProfile, AboutWritePayload } from '@/modules/about/types/about'

export async function fetchAbout(): Promise<AboutProfile> {
  const { data } = await http.get<AboutProfile>('/about')
  return data
}

export async function updateAbout(payload: AboutWritePayload): Promise<AboutProfile> {
  const { data } = await http.put<AboutProfile>('/about', payload)
  return data
}
