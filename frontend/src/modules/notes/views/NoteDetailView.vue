<script setup lang="ts">
import { onMounted, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import { fetchNoteBySlug } from '@/modules/notes/services/noteService'
import type { NoteItem } from '@/modules/notes/types/note'

const route = useRoute()
const note = ref<NoteItem | null>(null)
const loading = ref(false)
const error = ref<string | null>(null)

async function loadNote() {
  const slug = String(route.params.slug ?? '')
  if (!slug) {
    error.value = 'Missing slug'
    note.value = null
    return
  }

  loading.value = true
  error.value = null
  try {
    note.value = await fetchNoteBySlug(slug)
  } catch (e) {
    error.value = e instanceof Error ? e.message : 'Failed to load note'
    note.value = null
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  void loadNote()
})

watch(
  () => route.params.slug,
  () => {
    void loadNote()
  },
)
</script>

<template>
  <section class="mx-auto max-w-3xl px-4 py-12">
    <div class="mb-8">
      <RouterLink to="/notes" class="text-sm text-teal-300 hover:underline">
        ← 返回笔记列表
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

    <article v-else-if="note">
      <p class="mb-2 text-sm tracking-wide text-teal-300/80">Notes</p>
      <h1 class="mb-3 text-3xl font-semibold tracking-tight text-zinc-50">{{ note.title }}</h1>
      <p v-if="note.summary" class="mb-8 text-zinc-400">{{ note.summary }}</p>
      <div
        class="whitespace-pre-wrap text-base leading-7 text-zinc-200"
      >
        {{ note.body || '暂无正文' }}
      </div>
      <p class="mt-10 text-xs text-zinc-500">slug: {{ note.slug }}</p>
    </article>
  </section>
</template>
