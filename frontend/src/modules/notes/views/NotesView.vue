<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useAuthStore } from '@/modules/auth/stores/auth'
import { fetchNotes } from '@/modules/notes/services/noteService'
import type { NoteItem } from '@/modules/notes/types/note'

const authStore = useAuthStore()
const notes = ref<NoteItem[]>([])
const loading = ref(false)
const error = ref<string | null>(null)

onMounted(async () => {
  loading.value = true
  error.value = null
  try {
    notes.value = await fetchNotes()
  } catch (e) {
    error.value = e instanceof Error ? e.message : 'Failed to load notes'
    notes.value = []
  } finally {
    loading.value = false
  }
})
</script>

<template>
  <section class="page-shell">
    <div class="page-header">
      <div>
        <p class="page-kicker">Notes</p>
        <h1 class="page-title">文章 / 笔记</h1>
        <p class="page-lead">公开笔记列表。点击标题可查看正文详情。</p>
      </div>
      <RouterLink v-if="authStore.isLoggedIn" to="/notes/admin" class="page-admin-link">
        管理笔记
      </RouterLink>
    </div>

    <div v-if="loading" class="state-box">加载中…</div>
    <div v-else-if="error" class="state-box state-box-error">{{ error }}</div>

    <ul v-else class="space-y-4">
      <li v-for="note in notes" :key="note.id" class="surface-card">
        <RouterLink :to="`/notes/${note.slug}`" class="item-title item-title-link">
          {{ note.title }}
        </RouterLink>
        <p class="item-summary">{{ note.summary || '暂无摘要' }}</p>
        <p class="mt-3 text-xs text-[var(--color-fg-muted)]">slug: {{ note.slug }}</p>
      </li>

      <li v-if="notes.length === 0" class="state-box state-box-empty">暂无笔记</li>
    </ul>
  </section>
</template>
