import { defineStore } from 'pinia'
import { computed, ref } from 'vue'
import { fetchMe, login as loginRequest } from '@/modules/auth/services/authService'
import {
  clearAuthSession,
  getStoredUsername,
  getToken,
  setAuthSession,
} from '@/modules/auth/utils/tokenStorage'

export const useAuthStore = defineStore('auth', () => {
  const token = ref<string | null>(getToken())
  const username = ref<string | null>(getStoredUsername())

  const isLoggedIn = computed(() => Boolean(token.value))

  async function login(user: string, password: string) {
    const result = await loginRequest({ username: user, password })
    token.value = result.token
    username.value = result.username
    setAuthSession(result.token, result.username)
  }

  function logout() {
    token.value = null
    username.value = null
    clearAuthSession()
  }

  async function hydrateFromServer() {
    if (!token.value) {
      return
    }
    try {
      const me = await fetchMe()
      username.value = me.username
    } catch {
      logout()
    }
  }

  return {
    token,
    username,
    isLoggedIn,
    login,
    logout,
    hydrateFromServer,
  }
})
