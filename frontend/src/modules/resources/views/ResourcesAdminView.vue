<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import axios from 'axios'
import {
  createResource,
  deleteResource,
  fetchResources,
  fetchTrashedResources,
  restoreResource,
  updateResource,
} from '@/modules/resources/services/resourceService'
import type { ResourceItem, ResourceWritePayload } from '@/modules/resources/types/resource'

const resources = ref<ResourceItem[]>([])
const trashedResources = ref<ResourceItem[]>([])
const loading = ref(false)
const trashLoading = ref(false)
const saving = ref(false)
const error = ref<string | null>(null)
const formError = ref<string | null>(null)
const editingId = ref<number | null>(null)

const form = reactive({
  title: '',
  summary: '',
  url: '',
  category: '',
  sort: 1,
})

function axiosMessage(e: unknown, fallback: string): string {
  if (axios.isAxiosError(e)) {
    const message = (e.response?.data as { message?: string } | undefined)?.message
    return message ?? e.message
  }
  return e instanceof Error ? e.message : fallback
}

async function loadResources() {
  loading.value = true
  error.value = null
  try {
    resources.value = await fetchResources()
  } catch (e) {
    error.value = axiosMessage(e, 'Failed to load resources')
    resources.value = []
  } finally {
    loading.value = false
  }
}

async function loadTrash() {
  trashLoading.value = true
  try {
    trashedResources.value = await fetchTrashedResources()
  } catch (e) {
    error.value = axiosMessage(e, '加载回收站失败')
    trashedResources.value = []
  } finally {
    trashLoading.value = false
  }
}

async function refreshAll() {
  await Promise.all([loadResources(), loadTrash()])
}

function resetForm() {
  editingId.value = null
  form.title = ''
  form.summary = ''
  form.url = ''
  form.category = ''
  form.sort = 1
  formError.value = null
}

function startEdit(item: ResourceItem) {
  editingId.value = item.id
  form.title = item.title
  form.summary = item.summary ?? ''
  form.url = item.url ?? ''
  form.category = item.category ?? ''
  form.sort = item.sort
  formError.value = null
}

function toPayload(): ResourceWritePayload {
  return {
    title: form.title.trim(),
    summary: form.summary.trim() || null,
    url: form.url.trim() || null,
    category: form.category.trim() || null,
    sort: form.sort,
  }
}

async function submitForm() {
  formError.value = null
  if (!form.title.trim()) {
    formError.value = '标题为必填项'
    return
  }

  saving.value = true
  try {
    const payload = toPayload()
    if (editingId.value == null) {
      await createResource(payload)
    } else {
      await updateResource(editingId.value, payload)
    }
    resetForm()
    await refreshAll()
  } catch (e) {
    formError.value = axiosMessage(e, '保存失败')
  } finally {
    saving.value = false
  }
}

async function removeResource(item: ResourceItem) {
  const confirmed = window.confirm(`确认软删除「${item.title}」？可在回收站恢复。`)
  if (!confirmed) {
    return
  }
  try {
    await deleteResource(item.id)
    if (editingId.value === item.id) {
      resetForm()
    }
    await refreshAll()
  } catch (e) {
    error.value = axiosMessage(e, '删除失败')
  }
}

async function restoreResourceItem(item: ResourceItem) {
  try {
    await restoreResource(item.id)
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
        <p class="mb-2 text-sm tracking-wide text-teal-300/80">Resources Admin</p>
        <h1 class="text-3xl font-semibold tracking-tight text-zinc-50">资源管理</h1>
        <p class="mt-2 max-w-xl text-sm text-zinc-400">
          资源 CRUD。写接口需 JWT；删除进回收站，可恢复。公开列表只显示 ACTIVE。
        </p>
      </div>
      <div class="flex flex-wrap gap-4 text-sm">
        <RouterLink to="/admin" class="text-teal-300 hover:underline">管理中心</RouterLink>
        <RouterLink to="/resources" class="text-zinc-400 hover:underline">返回公开资源</RouterLink>
      </div>
    </div>

    <div
      v-if="error"
      class="mb-6 rounded-lg border border-rose-500/30 bg-rose-500/10 px-4 py-3 text-rose-200"
    >
      {{ error }}
    </div>

    <form
      class="mb-8 space-y-4 rounded-lg border border-white/10 bg-zinc-900/50 p-4"
      @submit.prevent="submitForm"
    >
      <h2 class="text-sm font-medium text-zinc-300">
        {{ editingId == null ? '新增资源' : `编辑资源 #${editingId}` }}
      </h2>

      <div class="grid gap-4 sm:grid-cols-2">
        <label class="block text-sm text-zinc-300 sm:col-span-2">
          标题 *
          <input
            v-model="form.title"
            class="mt-1 w-full rounded-md border border-white/10 bg-zinc-950 px-3 py-2 text-zinc-100 outline-none focus:border-teal-400/50"
            required
          />
        </label>
        <label class="block text-sm text-zinc-300 sm:col-span-2">
          简介
          <textarea
            v-model="form.summary"
            rows="3"
            class="mt-1 w-full rounded-md border border-white/10 bg-zinc-950 px-3 py-2 text-zinc-100 outline-none focus:border-teal-400/50"
          />
        </label>
        <label class="block text-sm text-zinc-300">
          URL
          <input
            v-model="form.url"
            type="url"
            class="mt-1 w-full rounded-md border border-white/10 bg-zinc-950 px-3 py-2 text-zinc-100 outline-none focus:border-teal-400/50"
          />
        </label>
        <label class="block text-sm text-zinc-300">
          分类
          <input
            v-model="form.category"
            class="mt-1 w-full rounded-md border border-white/10 bg-zinc-950 px-3 py-2 text-zinc-100 outline-none focus:border-teal-400/50"
            placeholder="如 Docs / Frontend"
          />
        </label>
        <label class="block text-sm text-zinc-300">
          排序
          <input
            v-model.number="form.sort"
            type="number"
            class="mt-1 w-full rounded-md border border-white/10 bg-zinc-950 px-3 py-2 text-zinc-100 outline-none focus:border-teal-400/50"
          />
        </label>
      </div>

      <p v-if="formError" class="text-sm text-rose-300">{{ formError }}</p>

      <div class="flex flex-wrap gap-3">
        <button
          type="submit"
          class="rounded-md bg-teal-400 px-4 py-2 text-sm font-medium text-zinc-950 disabled:opacity-60"
          :disabled="saving"
        >
          {{ saving ? '保存中…' : editingId == null ? '创建资源' : '更新资源' }}
        </button>
        <button
          v-if="editingId != null"
          type="button"
          class="rounded-md border border-white/15 px-4 py-2 text-sm text-zinc-300"
          @click="resetForm"
        >
          取消编辑
        </button>
      </div>
    </form>

    <div
      v-if="loading"
      class="rounded-lg border border-white/10 bg-white/5 px-4 py-6 text-zinc-300"
    >
      加载中…
    </div>

    <div v-else class="overflow-x-auto rounded-lg border border-white/10">
      <table class="min-w-full text-left text-sm">
        <thead class="border-b border-white/10 bg-zinc-900/80 text-zinc-400">
          <tr>
            <th class="px-3 py-3 font-medium">标题</th>
            <th class="px-3 py-3 font-medium">分类</th>
            <th class="px-3 py-3 font-medium">排序</th>
            <th class="px-3 py-3 font-medium">操作</th>
          </tr>
        </thead>
        <tbody>
          <tr
            v-for="item in resources"
            :key="item.id"
            class="border-b border-white/5 text-zinc-200"
          >
            <td class="px-3 py-3">
              <div class="font-medium text-zinc-100">{{ item.title }}</div>
              <div class="mt-1 max-w-md truncate text-xs text-zinc-500">
                {{ item.url || item.summary || '暂无链接' }}
              </div>
            </td>
            <td class="px-3 py-3 text-zinc-400">{{ item.category || '未分类' }}</td>
            <td class="px-3 py-3 text-zinc-400">{{ item.sort }}</td>
            <td class="px-3 py-3">
              <div class="flex gap-3">
                <button
                  class="text-teal-300 hover:underline"
                  type="button"
                  @click="startEdit(item)"
                >
                  编辑
                </button>
                <button
                  class="text-rose-300 hover:underline"
                  type="button"
                  @click="removeResource(item)"
                >
                  删除
                </button>
              </div>
            </td>
          </tr>
          <tr v-if="resources.length === 0">
            <td colspan="4" class="px-3 py-8 text-center text-zinc-500">暂无有效资源</td>
          </tr>
        </tbody>
      </table>
    </div>

    <section class="mt-12">
      <h2 class="mb-4 text-xl font-medium text-zinc-100">回收站</h2>
      <p class="mb-4 text-sm text-zinc-500">软删除的资源会出现在这里，恢复后重新出现在公开列表。</p>

      <div
        v-if="trashLoading"
        class="rounded-lg border border-white/10 bg-white/5 px-4 py-6 text-zinc-300"
      >
        回收站加载中…
      </div>

      <div v-else class="overflow-x-auto rounded-lg border border-white/10">
        <table class="min-w-full text-left text-sm">
          <thead class="border-b border-white/10 bg-zinc-900/80 text-zinc-400">
            <tr>
              <th class="px-3 py-3 font-medium">标题</th>
              <th class="px-3 py-3 font-medium">分类</th>
              <th class="px-3 py-3 font-medium">操作</th>
            </tr>
          </thead>
          <tbody>
            <tr
              v-for="item in trashedResources"
              :key="item.id"
              class="border-b border-white/5 text-zinc-200"
            >
              <td class="px-3 py-3">
                <div class="font-medium text-zinc-100">{{ item.title }}</div>
                <div class="mt-1 max-w-md truncate text-xs text-zinc-500">
                  {{ item.url || item.summary || '暂无链接' }}
                </div>
              </td>
              <td class="px-3 py-3 text-zinc-400">{{ item.category || '未分类' }}</td>
              <td class="px-3 py-3">
                <button
                  class="text-teal-300 hover:underline"
                  type="button"
                  @click="restoreResourceItem(item)"
                >
                  恢复
                </button>
              </td>
            </tr>
            <tr v-if="trashedResources.length === 0">
              <td colspan="3" class="px-3 py-6 text-center text-zinc-500">暂无已删除资源</td>
            </tr>
          </tbody>
        </table>
      </div>
    </section>
  </section>
</template>
