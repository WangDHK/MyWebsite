<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import { fetchNoteBySlug } from '@/modules/notes/services/noteService'
import { renderMarkdown } from '@/modules/notes/utils/markdown'
import type { NoteItem } from '@/modules/notes/types/note'

const route = useRoute()
const note = ref<NoteItem | null>(null)
const loading = ref(false)
const error = ref<string | null>(null)

const renderedBody = computed(() => renderMarkdown(note.value?.body))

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
      <div class="note-md" v-html="renderedBody" />
      <p class="mt-10 text-xs text-zinc-500">slug: {{ note.slug }}</p>
    </article>
  </section>
</template>

<style scoped>
.note-md {
  color: rgb(228 228 231);
  font-size: 1rem;
  line-height: 1.75;
}

.note-md :deep(h2) {
  margin: 1.75rem 0 0.75rem;
  font-size: 1.35rem;
  font-weight: 600;
  color: rgb(250 250 250);
}

.note-md :deep(h3) {
  margin: 1.5rem 0 0.5rem;
  font-size: 1.15rem;
  font-weight: 600;
  color: rgb(244 244 245);
}

.note-md :deep(p) {
  margin: 0.75rem 0;
}

.note-md :deep(ul),
.note-md :deep(ol) {
  margin: 0.75rem 0;
  padding-left: 1.25rem;
}

.note-md :deep(li) {
  margin: 0.25rem 0;
}

.note-md :deep(ul) {
  list-style: disc;
}

.note-md :deep(ol) {
  list-style: decimal;
}

.note-md :deep(a) {
  color: rgb(94 234 212);
  text-decoration: underline;
}

.note-md :deep(code) {
  border-radius: 0.25rem;
  background: rgb(24 24 27);
  padding: 0.125rem 0.35rem;
  font-size: 0.875rem;
  color: rgb(204 251 241);
}

.note-md :deep(pre) {
  margin: 1rem 0;
  overflow-x: auto;
  border-radius: 0.5rem;
  border: 1px solid rgb(255 255 255 / 0.1);
  background: rgb(9 9 11);
  padding: 0.875rem 1rem;
}

.note-md :deep(pre code) {
  background: transparent;
  padding: 0;
}

.note-md :deep(blockquote) {
  margin: 1rem 0;
  border-left: 3px solid rgb(45 212 191 / 0.5);
  padding-left: 0.875rem;
  color: rgb(161 161 170);
}

.note-md :deep(hr) {
  margin: 1.5rem 0;
  border-color: rgb(255 255 255 / 0.1);
}
</style>
