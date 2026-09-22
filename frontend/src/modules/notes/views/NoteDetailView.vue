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
  <section class="page-shell">
    <RouterLink to="/notes" class="page-back-link">← 返回笔记列表</RouterLink>

    <div v-if="loading" class="state-box">加载中…</div>
    <div v-else-if="error" class="state-box state-box-error">{{ error }}</div>

    <article v-else-if="note">
      <p class="page-kicker">Notes</p>
      <h1 class="page-title">{{ note.title }}</h1>
      <p v-if="note.summary" class="page-lead mb-8">{{ note.summary }}</p>
      <div class="note-md" v-html="renderedBody" />
      <p class="mt-10 text-xs text-[var(--color-fg-muted)]">slug: {{ note.slug }}</p>
    </article>
  </section>
</template>

<style scoped>
.note-md {
  color: var(--color-fg);
  font-size: 1rem;
  line-height: 1.75;
}

.note-md :deep(h2) {
  margin: 1.75rem 0 0.75rem;
  font-family: var(--font-display);
  font-size: 1.35rem;
  font-weight: 600;
  color: var(--color-fg);
}

.note-md :deep(h3) {
  margin: 1.5rem 0 0.5rem;
  font-family: var(--font-display);
  font-size: 1.15rem;
  font-weight: 600;
  color: var(--color-fg);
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
  color: var(--color-accent);
  text-decoration: underline;
}

.note-md :deep(code) {
  border-radius: var(--radius-sm);
  background: var(--color-bg-muted);
  padding: 0.125rem 0.35rem;
  font-size: 0.875rem;
  color: var(--color-accent);
}

.note-md :deep(pre) {
  margin: 1rem 0;
  overflow-x: auto;
  border-radius: var(--radius-md);
  border: 1px solid var(--color-border);
  background: var(--color-bg-base);
  padding: 0.875rem 1rem;
}

.note-md :deep(pre code) {
  background: transparent;
  padding: 0;
  color: var(--color-fg);
}

.note-md :deep(blockquote) {
  margin: 1rem 0;
  border-left: 3px solid color-mix(in srgb, var(--color-accent) 50%, transparent);
  padding-left: 0.875rem;
  color: var(--color-fg-muted);
}

.note-md :deep(hr) {
  margin: 1.5rem 0;
  border-color: var(--color-border);
}
</style>
