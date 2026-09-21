<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import axios from 'axios'
import {
  createNavigationLink,
  deleteNavigationLink,
  fetchNavigationTree,
  updateNavigationLink,
} from '@/modules/navigation/services/navigationService'
import type {
  NavigationCategory,
  NavigationLink,
  NavigationWritePayload,
} from '@/modules/navigation/types/navigation'

const categories = ref<NavigationCategory[]>([])
const loading = ref(false)
const saving = ref(false)
const error = ref<string | null>(null)
const formError = ref<string | null>(null)
const editingId = ref<number | null>(null)

const form = reactive({
  name: '',
  description: '',
  url: '',
  icon: '',
  categoryId: 0,
  sort: 1,
})

const flatLinks = computed(() => {
  const rows: Array<NavigationLink & { categoryName: string }> = []
  for (const category of categories.value) {
    for (const link of category.links) {
      rows.push({ ...link, categoryName: category.name })
    }
  }
  return rows.sort((a, b) => a.categoryId - b.categoryId || a.sort - b.sort || a.id - b.id)
})

async function loadTree() {
  loading.value = true
  error.value = null
  try {
    const tree = await fetchNavigationTree()
    categories.value = tree.categories
    if (form.categoryId === 0 && tree.categories[0]) {
      form.categoryId = tree.categories[0].id
    }
  } catch (e) {
    error.value = e instanceof Error ? e.message : 'Failed to load navigation'
    categories.value = []
  } finally {
    loading.value = false
  }
}

function resetForm() {
  editingId.value = null
  form.name = ''
  form.description = ''
  form.url = ''
  form.icon = ''
  form.categoryId = categories.value[0]?.id ?? 0
  form.sort = 1
  formError.value = null
}

function startEdit(link: NavigationLink) {
  editingId.value = link.id
  form.name = link.name
  form.description = link.description ?? ''
  form.url = link.url
  form.icon = link.icon ?? ''
  form.categoryId = link.categoryId
  form.sort = link.sort
  formError.value = null
}

function toPayload(): NavigationWritePayload {
  return {
    name: form.name.trim(),
    description: form.description.trim() || null,
    url: form.url.trim(),
    icon: form.icon.trim() || null,
    categoryId: form.categoryId,
    sort: form.sort,
  }
}

async function submitForm() {
  formError.value = null
  if (!form.name.trim() || !form.url.trim() || !form.categoryId) {
    formError.value = '名称、URL、分类为必填项'
    return
  }

  saving.value = true
  try {
    const payload = toPayload()
    if (editingId.value == null) {
      await createNavigationLink(payload)
    } else {
      await updateNavigationLink(editingId.value, payload)
    }
    resetForm()
    await loadTree()
  } catch (e) {
    if (axios.isAxiosError(e)) {
      const message = (e.response?.data as { message?: string } | undefined)?.message
      formError.value = message ?? e.message
    } else {
      formError.value = e instanceof Error ? e.message : '保存失败'
    }
  } finally {
    saving.value = false
  }
}

async function removeLink(link: NavigationLink) {
  const confirmed = window.confirm(`确认软删除「${link.name}」？公开页将不再显示。`)
  if (!confirmed) {
    return
  }
  try {
    await deleteNavigationLink(link.id)
    if (editingId.value === link.id) {
      resetForm()
    }
    await loadTree()
  } catch (e) {
    error.value = e instanceof Error ? e.message : '删除失败'
  }
}

onMounted(() => {
  void loadTree()
})
</script>

<template>
  <section class="mx-auto max-w-4xl px-4 py-12">
    <div class="mb-8 flex flex-wrap items-end justify-between gap-4">
      <div>
        <p class="mb-2 text-sm tracking-wide text-teal-300/80">Navigation Admin</p>
        <h1 class="text-3xl font-semibold tracking-tight text-zinc-50">链接管理</h1>
        <p class="mt-2 max-w-xl text-sm text-zinc-400">
          对本机开放的 CRUD（暂无登录）。删除为软删除：status 变为 INACTIVE。
        </p>
      </div>
      <RouterLink to="/navigation" class="text-sm text-teal-300 hover:underline">
        返回公开导航
      </RouterLink>
    </div>

    <div
      v-if="error"
      class="mb-6 rounded-lg border border-rose-500/30 bg-rose-500/10 px-4 py-3 text-rose-200"
    >
      {{ error }}
    </div>

    <form
      class="mb-10 space-y-4 rounded-lg border border-white/10 bg-zinc-900/50 p-4"
      @submit.prevent="submitForm"
    >
      <h2 class="text-lg font-medium text-zinc-100">
        {{ editingId == null ? '新增链接' : `编辑链接 #${editingId}` }}
      </h2>

      <div class="grid gap-4 sm:grid-cols-2">
        <label class="block text-sm text-zinc-300">
          名称 *
          <input
            v-model="form.name"
            class="mt-1 w-full rounded-md border border-white/10 bg-zinc-950 px-3 py-2 text-zinc-100 outline-none focus:border-teal-400/50"
            required
          />
        </label>
        <label class="block text-sm text-zinc-300">
          URL *
          <input
            v-model="form.url"
            type="url"
            class="mt-1 w-full rounded-md border border-white/10 bg-zinc-950 px-3 py-2 text-zinc-100 outline-none focus:border-teal-400/50"
            required
          />
        </label>
        <label class="block text-sm text-zinc-300 sm:col-span-2">
          简介
          <input
            v-model="form.description"
            class="mt-1 w-full rounded-md border border-white/10 bg-zinc-950 px-3 py-2 text-zinc-100 outline-none focus:border-teal-400/50"
          />
        </label>
        <label class="block text-sm text-zinc-300">
          分类 *
          <select
            v-model.number="form.categoryId"
            class="mt-1 w-full rounded-md border border-white/10 bg-zinc-950 px-3 py-2 text-zinc-100 outline-none focus:border-teal-400/50"
            required
          >
            <option v-for="category in categories" :key="category.id" :value="category.id">
              {{ category.name }}
            </option>
          </select>
        </label>
        <label class="block text-sm text-zinc-300">
          排序
          <input
            v-model.number="form.sort"
            type="number"
            class="mt-1 w-full rounded-md border border-white/10 bg-zinc-950 px-3 py-2 text-zinc-100 outline-none focus:border-teal-400/50"
          />
        </label>
        <label class="block text-sm text-zinc-300 sm:col-span-2">
          图标 URL（可选）
          <input
            v-model="form.icon"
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
          {{ saving ? '保存中…' : editingId == null ? '创建' : '更新' }}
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
            <th class="px-3 py-3 font-medium">名称</th>
            <th class="px-3 py-3 font-medium">分类</th>
            <th class="px-3 py-3 font-medium">排序</th>
            <th class="px-3 py-3 font-medium">操作</th>
          </tr>
        </thead>
        <tbody>
          <tr
            v-for="link in flatLinks"
            :key="link.id"
            class="border-b border-white/5 text-zinc-200"
          >
            <td class="px-3 py-3">
              <div class="font-medium text-zinc-100">{{ link.name }}</div>
              <div class="text-xs text-zinc-500">{{ link.url }}</div>
            </td>
            <td class="px-3 py-3 text-zinc-400">{{ link.categoryName }}</td>
            <td class="px-3 py-3 text-zinc-400">{{ link.sort }}</td>
            <td class="px-3 py-3">
              <div class="flex gap-3">
                <button class="text-teal-300 hover:underline" type="button" @click="startEdit(link)">
                  编辑
                </button>
                <button class="text-rose-300 hover:underline" type="button" @click="removeLink(link)">
                  删除
                </button>
              </div>
            </td>
          </tr>
          <tr v-if="flatLinks.length === 0">
            <td colspan="4" class="px-3 py-8 text-center text-zinc-500">暂无有效链接</td>
          </tr>
        </tbody>
      </table>
    </div>
  </section>
</template>
