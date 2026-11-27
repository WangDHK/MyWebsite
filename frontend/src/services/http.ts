import axios from 'axios'
import { getToken, clearAuthSession } from '@/modules/auth/utils/tokenStorage'

const http = axios.create({
  baseURL: import.meta.env.VITE_API_BASE,
  timeout: 10000,
  headers: {
    'Content-Type': 'application/json',
  },
})

http.interceptors.request.use((config) => {
  const token = getToken()
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

http.interceptors.response.use(
  (response) => response,
  (error: unknown) => {
    if (axios.isAxiosError(error) && error.response?.status === 401) {
      const url = error.config?.url ?? ''
      if (!url.includes('/auth/login')) {
        clearAuthSession()
        const path = `${window.location.pathname}${window.location.search}`
        if (!path.startsWith('/login')) {
          const redirect = encodeURIComponent(path || '/')
          window.location.assign(`/login?redirect=${redirect}`)
        }
      }
    }
    return Promise.reject(error)
  },
)

export default http
