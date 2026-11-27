<script setup lang="ts">
import { ref } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { useI18n } from 'vue-i18n'
import axios from 'axios'
import { useAuthStore } from '@/modules/auth/stores/auth'

const { t } = useI18n()
const authStore = useAuthStore()
const router = useRouter()
const route = useRoute()

const username = ref('admin')
const password = ref('')
const loading = ref(false)
const error = ref<string | null>(null)

async function submit() {
  error.value = null
  loading.value = true
  try {
    await authStore.login(username.value.trim(), password.value)
    const redirect = typeof route.query.redirect === 'string' ? route.query.redirect : '/'
    await router.replace(redirect)
  } catch (e) {
    if (axios.isAxiosError(e)) {
      const message = (e.response?.data as { message?: string } | undefined)?.message
      error.value = message ?? t('login.failed')
    } else {
      error.value = e instanceof Error ? e.message : t('login.failed')
    }
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <section class="mx-auto flex min-h-[calc(100vh-var(--shell-topbar-h))] max-w-md flex-col justify-center px-4 py-12">
    <p class="page-kicker">{{ t('login.kicker') }}</p>
    <h1 class="page-title">{{ t('login.title') }}</h1>
    <p class="page-lead mb-8">{{ t('login.lead') }}</p>

    <form class="glass-surface space-y-4 p-6" @submit.prevent="submit">
      <label class="field-label !mb-0">
        {{ t('login.username') }}
        <input v-model="username" class="field-input" autocomplete="username" required />
      </label>
      <label class="field-label !mb-0">
        {{ t('login.password') }}
        <input
          v-model="password"
          type="password"
          class="field-input"
          autocomplete="current-password"
          required
        />
      </label>

      <p v-if="error" class="text-sm text-rose-300">{{ error }}</p>

      <div class="flex flex-wrap items-center gap-3 pt-1">
        <button
          type="submit"
          class="rounded-[var(--radius-sm)] bg-[var(--color-accent)] px-5 py-2.5 text-sm font-medium text-[#120c22] transition hover:brightness-110 disabled:opacity-60"
          :disabled="loading"
        >
          {{ loading ? t('login.submitting') : t('login.submit') }}
        </button>
        <RouterLink to="/" class="text-sm text-[var(--color-fg-muted)] transition hover:text-[var(--color-accent)]">
          {{ t('login.backHome') }}
        </RouterLink>
      </div>
    </form>
  </section>
</template>
