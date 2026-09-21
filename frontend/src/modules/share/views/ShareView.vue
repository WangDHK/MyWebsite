<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useAuthStore } from '@/modules/auth/stores/auth'
import { fetchShares } from '@/modules/share/services/shareService'
import type { ShareItem } from '@/modules/share/types/share'

const authStore = useAuthStore()
const shares = ref<ShareItem[]>([])
const loading = ref(false)
const error = ref<string | null>(null)

onMounted(async () => {
  loading.value = true
  error.value = null
  try {
    shares.value = await fetchShares()
  } catch (e) {
    error.value = e instanceof Error ? e.message : 'Failed to load shares'
    shares.value = []
  } finally {
    loading.value = false
  }
})
</script>

<template>
  <section class="mx-auto max-w-3xl px-4 py-12">
    <div class="mb-10 flex flex-wrap items-end justify-between gap-4">
      <div>
        <p class="mb-2 text-sm tracking-wide text-teal-300/80">Share</p>
        <h1 class="mb-3 text-3xl font-semibold tracking-tight text-zinc-50">分享</h1>
        <p class="max-w-xl text-zinc-400">
          公开只读列表。对外推荐的链接与短评。
        </p>
      </div>
      <RouterLink
        v-if="authStore.isLoggedIn"
        to="/share/admin"
        class="text-sm text-teal-300 hover:underline"
      >
        管理分享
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

    <ul v-else class="space-y-4">
      <li
        v-for="item in shares"
        :key="item.id"
        class="rounded-lg border border-white/10 bg-zinc-900/60 px-4 py-5"
      >
        <div class="flex flex-wrap items-start justify-between gap-3">
          <div class="min-w-0 flex-1">
            <div class="flex flex-wrap items-center gap-2">
              <h2 class="text-lg font-medium text-zinc-100">{{ item.title }}</h2>
              <span
                v-if="item.source"
                class="rounded-md border border-white/10 px-2 py-0.5 text-xs text-zinc-400"
              >
                {{ item.source }}
              </span>
            </div>
            <p class="mt-2 text-sm text-zinc-400">
              {{ item.summary || '暂无简介' }}
            </p>
            <a
              v-if="item.url"
              :href="item.url"
              target="_blank"
              rel="noopener noreferrer"
              class="mt-3 inline-block text-sm text-teal-300 hover:underline"
            >
              打开链接 ↗
            </a>
          </div>
          <span
            class="shrink-0 rounded-md border border-teal-400/30 bg-teal-400/10 px-2 py-1 text-xs text-teal-200"
          >
            {{ item.status }}
          </span>
        </div>
      </li>

      <li
        v-if="shares.length === 0"
        class="rounded-lg border border-dashed border-white/15 px-4 py-8 text-center text-zinc-500"
      >
        暂无分享
      </li>
    </ul>
  </section>
</template>
