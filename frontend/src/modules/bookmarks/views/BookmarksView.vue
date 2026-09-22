<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useAuthStore } from '@/modules/auth/stores/auth'
import { fetchBookmarks } from '@/modules/bookmarks/services/bookmarkService'
import type { BookmarkItem } from '@/modules/bookmarks/types/bookmark'

const authStore = useAuthStore()
const bookmarks = ref<BookmarkItem[]>([])
const loading = ref(false)
const error = ref<string | null>(null)
const filter = ref('')

const filtered = computed(() => {
  const q = filter.value.trim().toLowerCase()
  if (!q) return bookmarks.value
  return bookmarks.value.filter((item) => {
    const hay = [item.title, item.summary ?? '', item.category ?? '', item.url]
      .join(' ')
      .toLowerCase()
    return hay.includes(q)
  })
})

onMounted(async () => {
  loading.value = true
  error.value = null
  try {
    bookmarks.value = await fetchBookmarks()
  } catch (e) {
    error.value = e instanceof Error ? e.message : 'Failed to load bookmarks'
    bookmarks.value = []
  } finally {
    loading.value = false
  }
})
</script>

<template>
  <section class="mx-auto max-w-3xl px-4 py-12">
    <div class="mb-10 flex flex-wrap items-end justify-between gap-4">
      <div>
        <p class="mb-2 text-sm tracking-wide text-teal-300/80">Bookmarks</p>
        <h1 class="mb-3 text-3xl font-semibold tracking-tight text-zinc-50">书签</h1>
        <p class="max-w-xl text-zinc-400">
          个人常用链接。公开只读；登录后可在管理页维护。
        </p>
      </div>
      <RouterLink
        v-if="authStore.isLoggedIn"
        to="/bookmarks/admin"
        class="text-sm text-teal-300 hover:underline"
      >
        管理书签
      </RouterLink>
    </div>

    <label class="mb-6 block text-sm text-zinc-400">
      搜索
      <input
        v-model="filter"
        type="search"
        placeholder="按标题、分类、简介过滤"
        class="mt-1 w-full rounded-md border border-white/10 bg-zinc-950 px-3 py-2 text-zinc-100 outline-none placeholder:text-zinc-600 focus:border-teal-400/50"
      />
    </label>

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
        v-for="item in filtered"
        :key="item.id"
        class="rounded-lg border border-white/10 bg-zinc-900/60 px-4 py-5"
      >
        <div class="flex flex-wrap items-start justify-between gap-3">
          <div class="min-w-0 flex-1">
            <div class="flex flex-wrap items-center gap-2">
              <h2 class="text-lg font-medium text-zinc-100">{{ item.title }}</h2>
              <span
                v-if="item.category"
                class="rounded-md border border-white/10 px-2 py-0.5 text-xs text-zinc-400"
              >
                {{ item.category }}
              </span>
            </div>
            <p class="mt-2 text-sm text-zinc-400">
              {{ item.summary || '暂无简介' }}
            </p>
            <a
              :href="item.url"
              target="_blank"
              rel="noopener noreferrer"
              class="mt-3 inline-block text-sm text-teal-300 hover:underline"
            >
              打开链接 ↗
            </a>
          </div>
        </div>
      </li>

      <li
        v-if="filtered.length === 0"
        class="rounded-lg border border-dashed border-white/15 px-4 py-8 text-center text-zinc-500"
      >
        {{ bookmarks.length === 0 ? '暂无书签' : '没有匹配的书签' }}
      </li>
    </ul>
  </section>
</template>
