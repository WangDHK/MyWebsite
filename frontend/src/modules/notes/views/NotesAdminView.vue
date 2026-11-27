<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import axios from 'axios'
import {
  createNote,
  deleteNote,
  fetchNotes,
  fetchTrashedNotes,
  restoreNote,
  updateNote,
} from '@/modules/notes/services/noteService'
import type { NoteItem, NoteWritePayload } from '@/modules/notes/types/note'

const notes = ref<NoteItem[]>([])
const trashedNotes = ref<NoteItem[]>([])
const loading = ref(false)
const trashLoading = ref(false)
const saving = ref(false)
const error = ref<string | null>(null)
const formError = ref<string | null>(null)
const editingId = ref<number | null>(null)

const form = reactive({
  title: '',
  summary: '',
  slug: '',
  body: '',
  sort: 1,
})

const slugPattern = /^[a-z0-9]+(?:-[a-z0-9]+)*$/

function axiosMessage(e: unknown, fallback: string): string {
  if (axios.isAxiosError(e)) {
    const message = (e.response?.data as { message?: string } | undefined)?.message
    return message ?? e.message
  }
  return e instanceof Error ? e.message : fallback
}

async function loadNotes() {
  loading.value = true
  error.value = null
  try {
    notes.value = await fetchNotes()
  } catch (e) {
    error.value = axiosMessage(e, 'Failed to load notes')
    notes.value = []
  } finally {
    loading.value = false
  }
}

async function loadTrash() {
  trashLoading.value = true
  try {
    trashedNotes.value = await fetchTrashedNotes()
  } catch (e) {
    error.value = axiosMessage(e, '加载回收站失败')
    trashedNotes.value = []
  } finally {
    trashLoading.value = false
  }
}

async function refreshAll() {
  await Promise.all([loadNotes(), loadTrash()])
}

function resetForm() {
  editingId.value = null
  form.title = ''
  form.summary = ''
  form.slug = ''
  form.body = ''
  form.sort = 1
  formError.value = null
}

function startEdit(note: NoteItem) {
  editingId.value = note.id
  form.title = note.title
  form.summary = note.summary ?? ''
  form.slug = note.slug
  form.body = note.body ?? ''
  form.sort = note.sort
  formError.value = null
}

function toPayload(): NoteWritePayload {
  return {
    title: form.title.trim(),
    summary: form.summary.trim() || null,
    slug: form.slug.trim(),
    body: form.body.trim() || null,
    sort: form.sort,
  }
}

async function submitForm() {
  formError.value = null
  if (!form.title.trim() || !form.slug.trim()) {
    formError.value = '标题与 slug 为必填项'
    return
  }
  if (!slugPattern.test(form.slug.trim())) {
    formError.value = 'slug 需为小写 kebab-case，例如 vertical-slice'
    return
  }

  saving.value = true
  try {
    const payload = toPayload()
    if (editingId.value == null) {
      await createNote(payload)
    } else {
      await updateNote(editingId.value, payload)
    }
    resetForm()
    await refreshAll()
  } catch (e) {
    formError.value = axiosMessage(e, '保存失败')
  } finally {
    saving.value = false
  }
}

async function removeNote(note: NoteItem) {
  const confirmed = window.confirm(`确认软删除「${note.title}」？可在回收站恢复。`)
  if (!confirmed) {
    return
  }
  try {
    await deleteNote(note.id)
    if (editingId.value === note.id) {
      resetForm()
    }
    await refreshAll()
  } catch (e) {
    error.value = axiosMessage(e, '删除失败')
  }
}

async function restoreNoteItem(note: NoteItem) {
  try {
    await restoreNote(note.id)
    await refreshAll()
  } catch (e) {
    error.value = axiosMessage(e, '恢复失败')
  }
}

onMounted(() => {
  void refreshAll()
})
</script>

<template>
  <section class="mx-auto max-w-4xl px-4 py-12">
    <div class="mb-8 flex flex-wrap items-end justify-between gap-4">
      <div>
        <p class="mb-2 text-sm tracking-wide text-[var(--color-accent)]">Notes Admin</p>
        <h1 class="text-3xl font-semibold tracking-tight text-[var(--color-fg)]">笔记管理</h1>
        <p class="mt-2 max-w-xl text-sm text-[var(--color-fg-muted)]">
          笔记 CRUD。写接口需 JWT；slug 唯一；正文支持 Markdown；删除进回收站可恢复。
        </p>
      </div>
      <div class="flex flex-wrap gap-4 text-sm">
        <RouterLink to="/admin" class="text-[var(--color-accent)] hover:underline">管理中心</RouterLink>
        <RouterLink to="/notes" class="text-[var(--color-fg-muted)] hover:underline">返回公开笔记</RouterLink>
      </div>
    </div>

    <div
      v-if="error"
      class="mb-6 rounded-lg border border-rose-500/30 bg-rose-500/10 px-4 py-3 text-rose-200"
    >
      {{ error }}
    </div>

    <form
      class="mb-8 glass-surface space-y-4 p-4"
      @submit.prevent="submitForm"
    >
      <h2 class="text-sm font-medium text-[var(--color-fg-muted)]">
        {{ editingId == null ? '新增笔记' : `编辑笔记 #${editingId}` }}
      </h2>

      <div class="grid gap-4 sm:grid-cols-2">
        <label class="block text-sm text-[var(--color-fg-muted)] sm:col-span-2">
          标题 *
          <input
            v-model="form.title"
            class="mt-1 w-full rounded-md border border-[var(--color-border)] bg-[var(--glass-panel-bg-strong)] px-3 py-2 text-[var(--color-fg)] outline-none focus:border-[var(--color-accent)]/50"
            required
          />
        </label>
        <label class="block text-sm text-[var(--color-fg-muted)] sm:col-span-2">
          摘要
          <textarea
            v-model="form.summary"
            rows="3"
            class="mt-1 w-full rounded-md border border-[var(--color-border)] bg-[var(--glass-panel-bg-strong)] px-3 py-2 text-[var(--color-fg)] outline-none focus:border-[var(--color-accent)]/50"
          />
        </label>
        <label class="block text-sm text-[var(--color-fg-muted)] sm:col-span-2">
          正文
          <textarea
            v-model="form.body"
            rows="8"
            class="mt-1 w-full rounded-md border border-[var(--color-border)] bg-[var(--glass-panel-bg-strong)] px-3 py-2 font-mono text-sm text-[var(--color-fg)] outline-none focus:border-[var(--color-accent)]/50"
            placeholder="支持 Markdown（标题、列表、代码块、链接等）"
          />
        </label>
        <label class="block text-sm text-[var(--color-fg-muted)]">
          slug *
          <input
            v-model="form.slug"
            class="mt-1 w-full rounded-md border border-[var(--color-border)] bg-[var(--glass-panel-bg-strong)] px-3 py-2 text-[var(--color-fg)] outline-none focus:border-[var(--color-accent)]/50"
            placeholder="vertical-slice-development"
            required
          />
        </label>
        <label class="block text-sm text-[var(--color-fg-muted)]">
          排序
          <input
            v-model.number="form.sort"
            type="number"
            class="mt-1 w-full rounded-md border border-[var(--color-border)] bg-[var(--glass-panel-bg-strong)] px-3 py-2 text-[var(--color-fg)] outline-none focus:border-[var(--color-accent)]/50"
          />
        </label>
      </div>

      <p v-if="formError" class="text-sm text-rose-300">{{ formError }}</p>

      <div class="flex flex-wrap gap-3">
        <button
          type="submit"
          class="rounded-[var(--radius-sm)] bg-[var(--color-accent)] px-4 py-2 text-sm font-medium text-[#120c22] disabled:opacity-60"
          :disabled="saving"
        >
          {{ saving ? '保存中…' : editingId == null ? '创建笔记' : '更新笔记' }}
        </button>
        <button
          v-if="editingId != null"
          type="button"
          class="rounded-md border border-white/15 px-4 py-2 text-sm text-[var(--color-fg-muted)]"
          @click="resetForm"
        >
          取消编辑
        </button>
      </div>
    </form>

    <div
      v-if="loading"
      class="glass-surface px-4 py-6 text-[var(--color-fg-muted)]"
    >
      加载中…
    </div>

    <div v-else class="glass-surface overflow-x-auto">
      <table class="min-w-full text-left text-sm">
        <thead class="border-b border-[var(--color-border)] bg-[var(--glass-panel-bg-strong)] text-[var(--color-fg-muted)]">
          <tr>
            <th class="px-3 py-3 font-medium">标题</th>
            <th class="px-3 py-3 font-medium">slug</th>
            <th class="px-3 py-3 font-medium">排序</th>
            <th class="px-3 py-3 font-medium">操作</th>
          </tr>
        </thead>
        <tbody>
          <tr
            v-for="note in notes"
            :key="note.id"
            class="border-b border-[var(--color-border)] text-[var(--color-fg)]"
          >
            <td class="px-3 py-3">
              <div class="font-medium text-[var(--color-fg)]">{{ note.title }}</div>
              <div class="mt-1 max-w-md truncate text-xs text-[var(--color-fg)]0">
                {{ note.summary || '暂无摘要' }}
              </div>
            </td>
            <td class="px-3 py-3 text-[var(--color-fg-muted)]">{{ note.slug }}</td>
            <td class="px-3 py-3 text-[var(--color-fg-muted)]">{{ note.sort }}</td>
            <td class="px-3 py-3">
              <div class="flex gap-3">
                <button
                  class="text-[var(--color-accent)] hover:underline"
                  type="button"
                  @click="startEdit(note)"
                >
                  编辑
                </button>
                <button
                  class="text-rose-300 hover:underline"
                  type="button"
                  @click="removeNote(note)"
                >
                  删除
                </button>
              </div>
            </td>
          </tr>
          <tr v-if="notes.length === 0">
            <td colspan="4" class="px-3 py-8 text-center text-[var(--color-fg)]0">暂无有效笔记</td>
          </tr>
        </tbody>
      </table>
    </div>

    <section class="mt-12">
      <h2 class="mb-4 text-xl font-medium text-[var(--color-fg)]">回收站</h2>
      <p class="mb-4 text-sm text-[var(--color-fg)]0">软删除的笔记会出现在这里，恢复后重新出现在公开列表。</p>

      <div
        v-if="trashLoading"
        class="glass-surface px-4 py-6 text-[var(--color-fg-muted)]"
      >
        回收站加载中…
      </div>

      <div v-else class="glass-surface overflow-x-auto">
        <table class="min-w-full text-left text-sm">
          <thead class="border-b border-[var(--color-border)] bg-[var(--glass-panel-bg-strong)] text-[var(--color-fg-muted)]">
            <tr>
              <th class="px-3 py-3 font-medium">标题</th>
              <th class="px-3 py-3 font-medium">slug</th>
              <th class="px-3 py-3 font-medium">操作</th>
            </tr>
          </thead>
          <tbody>
            <tr
              v-for="note in trashedNotes"
              :key="note.id"
              class="border-b border-[var(--color-border)] text-[var(--color-fg)]"
            >
              <td class="px-3 py-3">
                <div class="font-medium text-[var(--color-fg)]">{{ note.title }}</div>
                <div class="mt-1 max-w-md truncate text-xs text-[var(--color-fg)]0">
                  {{ note.summary || '暂无摘要' }}
                </div>
              </td>
              <td class="px-3 py-3 text-[var(--color-fg-muted)]">{{ note.slug }}</td>
              <td class="px-3 py-3">
                <button
                  class="text-[var(--color-accent)] hover:underline"
                  type="button"
                  @click="restoreNoteItem(note)"
                >
                  恢复
                </button>
              </td>
            </tr>
            <tr v-if="trashedNotes.length === 0">
              <td colspan="3" class="px-3 py-6 text-center text-[var(--color-fg)]0">暂无已删除笔记</td>
            </tr>
          </tbody>
        </table>
      </div>
    </section>
  </section>
</template>
