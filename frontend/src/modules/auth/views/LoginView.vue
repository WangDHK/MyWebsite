<script setup lang="ts">
import { ref } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import axios from 'axios'
import { useAuthStore } from '@/modules/auth/stores/auth'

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
    const redirect = typeof route.query.redirect === 'string' ? route.query.redirect : '/admin'
    await router.replace(redirect)
  } catch (e) {
    if (axios.isAxiosError(e)) {
      const message = (e.response?.data as { message?: string } | undefined)?.message
      error.value = message ?? '登录失败'
    } else {
      error.value = e instanceof Error ? e.message : '登录失败'
    }
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <section class="mx-auto flex min-h-[70vh] max-w-md flex-col justify-center px-4 py-12">
    <p class="page-kicker">Auth</p>
    <h1 class="page-title">管理员登录</h1>
    <p class="page-lead mb-8">JWT 保护写接口与管理页。开发默认账号见 README。</p>

    <form class="space-y-4" @submit.prevent="submit">
      <label class="field-label !mb-0">
        用户名
        <input v-model="username" class="field-input" autocomplete="username" required />
      </label>
      <label class="field-label !mb-0">
        密码
        <input
          v-model="password"
          type="password"
          class="field-input"
          autocomplete="current-password"
          required
        />
      </label>

      <p v-if="error" class="text-sm text-rose-300">{{ error }}</p>

      <button
        type="submit"
        class="rounded-[var(--radius-sm)] bg-[var(--color-accent)] px-4 py-2 text-sm font-medium text-[var(--color-bg-base)] disabled:opacity-60"
        :disabled="loading"
      >
        {{ loading ? '登录中…' : '登录' }}
      </button>
    </form>
  </section>
</template>
