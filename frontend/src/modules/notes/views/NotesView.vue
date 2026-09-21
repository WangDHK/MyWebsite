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
  <section class="mx-auto max-w-3xl px-4 py-12">
    <div class="mb-10 flex flex-wrap items-end justify-between gap-4">
      <div>
        <p class="mb-2 text-sm tracking-wide text-teal-300/80">Notes</p>
        <h1 class="mb-3 text-3xl font-semibold tracking-tight text-zinc-50">文章 / 笔记</h1>
        <p class="max-w-xl text-zinc-400">
          公开笔记列表。点击标题可查看正文详情。
        </p>
      </div>
      <RouterLink
        v-if="authStore.isLoggedIn"
        to="/notes/admin"
        class="text-sm text-teal-300 hover:underline"
      >
        管理笔记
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
        v-for="note in notes"
        :key="note.id"
        class="rounded-lg border border-white/10 bg-zinc-900/60 px-4 py-5"
      >
        <div class="flex flex-wrap items-start justify-between gap-3">
          <div class="min-w-0 flex-1">
            <RouterLink
              :to="`/notes/${note.slug}`"
              class="text-lg font-medium text-zinc-100 hover:text-teal-300"
            >
              {{ note.title }}
            </RouterLink>
            <p class="mt-2 text-sm text-zinc-400">
              {{ note.summary || '暂无摘要' }}
            </p>
            <p class="mt-3 text-xs text-zinc-500">slug: {{ note.slug }}</p>
          </div>
          <span
            class="shrink-0 rounded-md border border-teal-400/30 bg-teal-400/10 px-2 py-1 text-xs text-teal-200"
          >
            {{ note.status }}
          </span>
        </div>
      </li>

      <li
        v-if="notes.length === 0"
        class="rounded-lg border border-dashed border-white/15 px-4 py-8 text-center text-zinc-500"
      >
        暂无笔记
      </li>
    </ul>
  </section>
</template>
