<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useI18n } from 'vue-i18n'
import { useAuthStore } from '@/modules/auth/stores/auth'
import { fetchBookmarks } from '@/modules/bookmarks/services/bookmarkService'
import type { BookmarkItem } from '@/modules/bookmarks/types/bookmark'

const { t } = useI18n()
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
  <section class="page-shell">
    <div class="page-header">
      <div>
        <p class="page-kicker">{{ t('pages.bookmarks.kicker') }}</p>
        <h1 class="page-title">{{ t('pages.bookmarks.title') }}</h1>
        <p class="page-lead">{{ t('pages.bookmarks.lead') }}</p>
      </div>
      <RouterLink v-if="authStore.isLoggedIn" to="/bookmarks/admin" class="page-admin-link">
        {{ t('common.manageLink') }}
      </RouterLink>
    </div>

    <label class="field-label">
      搜索
      <input
        v-model="filter"
        type="search"
        placeholder="按标题、分类、简介过滤"
        class="field-input"
      />
    </label>

    <div v-if="loading" class="state-box">加载中…</div>
    <div v-else-if="error" class="state-box state-box-error">{{ error }}</div>

    <ul v-else class="space-y-4">
      <li v-for="item in filtered" :key="item.id" class="surface-card">
        <div class="flex flex-wrap items-center gap-2">
          <h2 class="item-title">{{ item.title }}</h2>
          <span v-if="item.category" class="item-meta">{{ item.category }}</span>
        </div>
        <p class="item-summary">{{ item.summary || '暂无简介' }}</p>
        <a :href="item.url" target="_blank" rel="noopener noreferrer" class="item-action">
          打开链接 ↗
        </a>
      </li>

      <li v-if="filtered.length === 0" class="state-box state-box-empty">
        {{ bookmarks.length === 0 ? '暂无书签' : '没有匹配的书签' }}
      </li>
    </ul>
  </section>
</template>
