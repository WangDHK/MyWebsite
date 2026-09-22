<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useAuthStore } from '@/modules/auth/stores/auth'
import { fetchAbout } from '@/modules/about/services/aboutService'
import type { AboutProfile } from '@/modules/about/types/about'

const authStore = useAuthStore()
const profile = ref<AboutProfile | null>(null)
const loading = ref(false)
const error = ref<string | null>(null)

onMounted(async () => {
  loading.value = true
  error.value = null
  try {
    profile.value = await fetchAbout()
  } catch (e) {
    error.value = e instanceof Error ? e.message : 'Failed to load about'
    profile.value = null
  } finally {
    loading.value = false
  }
})
</script>

<template>
  <section class="page-shell">
    <div class="page-header">
      <div>
        <p class="page-kicker">About</p>
        <h1 class="page-title">关于我</h1>
        <p class="page-lead">个人介绍与联系方式，数据来自 MySQL。</p>
      </div>
      <RouterLink v-if="authStore.isLoggedIn" to="/about/admin" class="page-admin-link">
        编辑资料
      </RouterLink>
    </div>

    <div v-if="loading" class="state-box">加载中…</div>
    <div v-else-if="error" class="state-box state-box-error">{{ error }}</div>

    <article v-else-if="profile" class="space-y-6">
      <div>
        <h2 class="font-display text-2xl font-semibold tracking-tight text-[var(--color-fg)]">
          {{ profile.displayName }}
        </h2>
        <p v-if="profile.headline" class="mt-2 text-lg text-[var(--color-fg-muted)]">
          {{ profile.headline }}
        </p>
      </div>

      <p class="whitespace-pre-wrap text-base leading-7 text-[var(--color-fg)]">
        {{ profile.bio || '暂无介绍' }}
      </p>

      <div class="flex flex-wrap gap-4 text-sm">
        <a
          v-if="profile.githubUrl"
          :href="profile.githubUrl"
          target="_blank"
          rel="noopener noreferrer"
          class="item-action"
        >
          GitHub ↗
        </a>
        <a
          v-if="profile.email"
          :href="`mailto:${profile.email}`"
          class="item-action item-action-muted"
        >
          {{ profile.email }}
        </a>
      </div>
    </article>
  </section>
</template>
