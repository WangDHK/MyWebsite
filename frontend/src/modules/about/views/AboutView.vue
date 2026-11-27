<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useI18n } from 'vue-i18n'
import { useAuthStore } from '@/modules/auth/stores/auth'
import { fetchAbout } from '@/modules/about/services/aboutService'
import type { AboutProfile } from '@/modules/about/types/about'

const { t } = useI18n()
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
        <p class="page-kicker">{{ t('pages.about.kicker') }}</p>
        <h1 class="page-title">{{ t('pages.about.title') }}</h1>
        <p class="page-lead">{{ t('pages.about.lead') }}</p>
      </div>
      <RouterLink v-if="authStore.isLoggedIn" to="/about/admin" class="page-admin-link">
        {{ t('common.editProfile') }}
      </RouterLink>
    </div>

    <div v-if="loading" class="state-box">{{ t('common.loading') }}</div>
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
