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
  <section class="mx-auto max-w-3xl px-4 py-12">
    <div class="mb-10 flex flex-wrap items-end justify-between gap-4">
      <div>
        <p class="mb-2 text-sm tracking-wide text-teal-300/80">About</p>
        <h1 class="mb-3 text-3xl font-semibold tracking-tight text-zinc-50">关于我</h1>
        <p class="max-w-xl text-zinc-400">个人介绍与联系方式，数据来自 MySQL。</p>
      </div>
      <RouterLink
        v-if="authStore.isLoggedIn"
        to="/about/admin"
        class="text-sm text-teal-300 hover:underline"
      >
        编辑资料
      </RouterLink>
    </div>

    <div
      v-if="loading"
      class="rounded-lg border border-white/10 bg-white/5 px-4 py-6 text-zinc-300"
    >
      加载中…
    </div>

    <div
      v-else-if="error"
      class="rounded-lg border border-rose-500/30 bg-rose-500/10 px-4 py-6 text-rose-200"
    >
      {{ error }}
    </div>

    <article v-else-if="profile" class="space-y-6">
      <div>
        <h2 class="text-2xl font-semibold tracking-tight text-zinc-50">
          {{ profile.displayName }}
        </h2>
        <p v-if="profile.headline" class="mt-2 text-lg text-zinc-400">
          {{ profile.headline }}
        </p>
      </div>

      <p class="whitespace-pre-wrap text-base leading-7 text-zinc-200">
        {{ profile.bio || '暂无介绍' }}
      </p>

      <div class="flex flex-wrap gap-4 text-sm">
        <a
          v-if="profile.githubUrl"
          :href="profile.githubUrl"
          target="_blank"
          rel="noopener noreferrer"
          class="text-teal-300 hover:underline"
        >
          GitHub ↗
        </a>
        <a
          v-if="profile.email"
          :href="`mailto:${profile.email}`"
          class="text-zinc-400 hover:text-zinc-200 hover:underline"
        >
          {{ profile.email }}
        </a>
      </div>
    </article>
  </section>
</template>
