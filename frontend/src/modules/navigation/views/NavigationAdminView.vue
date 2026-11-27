<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import axios from 'axios'
import {
  createNavCategory,
  createNavigationLink,
  deleteNavCategory,
  deleteNavigationLink,
  fetchNavigationTree,
  fetchTrashedNavCategories,
  fetchTrashedNavigationLinks,
  restoreNavCategory,
  restoreNavigationLink,
  updateNavCategory,
  updateNavigationLink,
} from '@/modules/navigation/services/navigationService'
import type {
  NavCategoryItem,
  NavigationCategory,
  NavigationLink,
  NavigationTrashLink,
  NavigationWritePayload,
} from '@/modules/navigation/types/navigation'

const categories = ref<NavigationCategory[]>([])
const trashedLinks = ref<NavigationTrashLink[]>([])
const trashedCategories = ref<NavCategoryItem[]>([])
const loading = ref(false)
const trashLoading = ref(false)
const savingLink = ref(false)
const savingCategory = ref(false)
const error = ref<string | null>(null)
const linkFormError = ref<string | null>(null)
const categoryFormError = ref<string | null>(null)
const editingLinkId = ref<number | null>(null)
const editingCategoryId = ref<number | null>(null)

const linkForm = reactive({
  name: '',
  description: '',
  url: '',
  icon: '',
  categoryId: 0,
  sort: 1,
})

const categoryForm = reactive({
  name: '',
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

function axiosMessage(e: unknown, fallback: string): string {
  if (axios.isAxiosError(e)) {
    const message = (e.response?.data as { message?: string } | undefined)?.message
    return message ?? e.message
  }
  return e instanceof Error ? e.message : fallback
}

async function loadTree() {
  loading.value = true
  error.value = null
  try {
    const tree = await fetchNavigationTree()
    categories.value = tree.categories
    if (linkForm.categoryId === 0 && tree.categories[0]) {
      linkForm.categoryId = tree.categories[0].id
    }
  } catch (e) {
    error.value = axiosMessage(e, 'Failed to load navigation')
    categories.value = []
  } finally {
    loading.value = false
  }
}

async function loadTrash() {
  trashLoading.value = true
  try {
    const [links, cats] = await Promise.all([
      fetchTrashedNavigationLinks(),
      fetchTrashedNavCategories(),
    ])
    trashedLinks.value = links
    trashedCategories.value = cats
  } catch (e) {
    error.value = axiosMessage(e, '加载回收站失败')
    trashedLinks.value = []
    trashedCategories.value = []
  } finally {
    trashLoading.value = false
  }
}

async function refreshAll() {
  await Promise.all([loadTree(), loadTrash()])
}

async function restoreCategoryItem(category: NavCategoryItem) {
  try {
    await restoreNavCategory(category.id)
    await refreshAll()
  } catch (e) {
    error.value = axiosMessage(e, '恢复分类失败')
  }
}

async function restoreLinkItem(link: NavigationTrashLink) {
  try {
    await restoreNavigationLink(link.id)
    await refreshAll()
  } catch (e) {
    error.value = axiosMessage(e, '恢复链接失败')
  }
}

function resetLinkForm() {
  editingLinkId.value = null
  linkForm.name = ''
  linkForm.description = ''
  linkForm.url = ''
  linkForm.icon = ''
  linkForm.categoryId = categories.value[0]?.id ?? 0
  linkForm.sort = 1
  linkFormError.value = null
}

function resetCategoryForm() {
  editingCategoryId.value = null
  categoryForm.name = ''
  categoryForm.sort = 1
  categoryFormError.value = null
}

function startEditLink(link: NavigationLink) {
  editingLinkId.value = link.id
  linkForm.name = link.name
  linkForm.description = link.description ?? ''
  linkForm.url = link.url
  linkForm.icon = link.icon ?? ''
  linkForm.categoryId = link.categoryId
  linkForm.sort = link.sort
  linkFormError.value = null
}

function startEditCategory(category: NavigationCategory) {
  editingCategoryId.value = category.id
  categoryForm.name = category.name
  categoryForm.sort = category.sort
  categoryFormError.value = null
}

function toLinkPayload(): NavigationWritePayload {
  return {
    name: linkForm.name.trim(),
    description: linkForm.description.trim() || null,
    url: linkForm.url.trim(),
    icon: linkForm.icon.trim() || null,
    categoryId: linkForm.categoryId,
    sort: linkForm.sort,
  }
}

async function submitLinkForm() {
  linkFormError.value = null
  if (!linkForm.name.trim() || !linkForm.url.trim() || !linkForm.categoryId) {
    linkFormError.value = '名称、URL、分类为必填项'
    return
  }

  savingLink.value = true
  try {
    const payload = toLinkPayload()
    if (editingLinkId.value == null) {
      await createNavigationLink(payload)
    } else {
      await updateNavigationLink(editingLinkId.value, payload)
    }
    resetLinkForm()
    await refreshAll()
  } catch (e) {
    linkFormError.value = axiosMessage(e, '保存失败')
  } finally {
    savingLink.value = false
  }
}

async function submitCategoryForm() {
  categoryFormError.value = null
  if (!categoryForm.name.trim()) {
    categoryFormError.value = '分类名称为必填项'
    return
  }

  savingCategory.value = true
  try {
    const payload = {
      name: categoryForm.name.trim(),
      sort: categoryForm.sort,
    }
    if (editingCategoryId.value == null) {
      await createNavCategory(payload)
    } else {
      await updateNavCategory(editingCategoryId.value, payload)
    }
    resetCategoryForm()
    await refreshAll()
  } catch (e) {
    categoryFormError.value = axiosMessage(e, '保存分类失败')
  } finally {
    savingCategory.value = false
  }
}

async function removeLink(link: NavigationLink) {
  const confirmed = window.confirm(`确认软删除「${link.name}」？公开页将不再显示。`)
  if (!confirmed) {
    return
  }
  try {
    await deleteNavigationLink(link.id)
    if (editingLinkId.value === link.id) {
      resetLinkForm()
    }
    await refreshAll()
  } catch (e) {
    error.value = axiosMessage(e, '删除失败')
  }
}

async function removeCategory(category: NavigationCategory) {
  const confirmed = window.confirm(
    `确认软删除分类「${category.name}」？若仍有活跃链接将失败。`,
  )
  if (!confirmed) {
    return
  }
  try {
    await deleteNavCategory(category.id)
    if (editingCategoryId.value === category.id) {
      resetCategoryForm()
    }
    await refreshAll()
    if (linkForm.categoryId === category.id) {
      linkForm.categoryId = categories.value[0]?.id ?? 0
    }
  } catch (e) {
    error.value = axiosMessage(e, '删除分类失败')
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
        <p class="mb-2 text-sm tracking-wide text-[var(--color-accent)]">Navigation Admin</p>
        <h1 class="text-3xl font-semibold tracking-tight text-[var(--color-fg)]">导航管理</h1>
        <p class="mt-2 max-w-xl text-sm text-[var(--color-fg-muted)]">
          分类与链接 CRUD。写接口需 JWT；删除进回收站，可恢复。有活跃链接时不能删分类。
        </p>
      </div>
      <div class="flex flex-wrap gap-4 text-sm">
        <RouterLink to="/admin" class="text-[var(--color-accent)] hover:underline">管理中心</RouterLink>
        <RouterLink to="/navigation" class="text-[var(--color-fg-muted)] hover:underline">返回公开导航</RouterLink>
      </div>
    </div>

    <div
      v-if="error"
      class="mb-6 rounded-lg border border-rose-500/30 bg-rose-500/10 px-4 py-3 text-rose-200"
    >
      {{ error }}
    </div>

    <!-- Categories -->
    <section class="mb-12">
      <h2 class="mb-4 text-xl font-medium text-[var(--color-fg)]">分类</h2>

      <form
        class="mb-6 glass-surface space-y-4 p-4"
        @submit.prevent="submitCategoryForm"
      >
        <h3 class="text-sm font-medium text-[var(--color-fg-muted)]">
          {{ editingCategoryId == null ? '新增分类' : `编辑分类 #${editingCategoryId}` }}
        </h3>
        <div class="grid gap-4 sm:grid-cols-2">
          <label class="block text-sm text-[var(--color-fg-muted)]">
            名称 *
            <input
              v-model="categoryForm.name"
              class="mt-1 w-full rounded-md border border-[var(--color-border)] bg-[var(--glass-panel-bg-strong)] px-3 py-2 text-[var(--color-fg)] outline-none focus:border-[var(--color-accent)]/50"
              required
            />
          </label>
          <label class="block text-sm text-[var(--color-fg-muted)]">
            排序
            <input
              v-model.number="categoryForm.sort"
              type="number"
              class="mt-1 w-full rounded-md border border-[var(--color-border)] bg-[var(--glass-panel-bg-strong)] px-3 py-2 text-[var(--color-fg)] outline-none focus:border-[var(--color-accent)]/50"
            />
          </label>
        </div>
        <p v-if="categoryFormError" class="text-sm text-rose-300">{{ categoryFormError }}</p>
        <div class="flex flex-wrap gap-3">
          <button
            type="submit"
            class="rounded-[var(--radius-sm)] bg-[var(--color-accent)] px-4 py-2 text-sm font-medium text-[#120c22] disabled:opacity-60"
            :disabled="savingCategory"
          >
            {{ savingCategory ? '保存中…' : editingCategoryId == null ? '创建分类' : '更新分类' }}
          </button>
          <button
            v-if="editingCategoryId != null"
            type="button"
            class="rounded-md border border-white/15 px-4 py-2 text-sm text-[var(--color-fg-muted)]"
            @click="resetCategoryForm"
          >
            取消编辑
          </button>
        </div>
      </form>

      <div class="glass-surface overflow-x-auto">
        <table class="min-w-full text-left text-sm">
          <thead class="border-b border-[var(--color-border)] bg-[var(--glass-panel-bg-strong)] text-[var(--color-fg-muted)]">
            <tr>
              <th class="px-3 py-3 font-medium">名称</th>
              <th class="px-3 py-3 font-medium">排序</th>
              <th class="px-3 py-3 font-medium">链接数</th>
              <th class="px-3 py-3 font-medium">操作</th>
            </tr>
          </thead>
          <tbody>
            <tr
              v-for="category in categories"
              :key="category.id"
              class="border-b border-[var(--color-border)] text-[var(--color-fg)]"
            >
              <td class="px-3 py-3 font-medium text-[var(--color-fg)]">{{ category.name }}</td>
              <td class="px-3 py-3 text-[var(--color-fg-muted)]">{{ category.sort }}</td>
              <td class="px-3 py-3 text-[var(--color-fg-muted)]">{{ category.links.length }}</td>
              <td class="px-3 py-3">
                <div class="flex gap-3">
                  <button
                    class="text-[var(--color-accent)] hover:underline"
                    type="button"
                    @click="startEditCategory(category)"
                  >
                    编辑
                  </button>
                  <button
                    class="text-rose-300 hover:underline"
                    type="button"
                    @click="removeCategory(category)"
                  >
                    删除
                  </button>
                </div>
              </td>
            </tr>
            <tr v-if="!loading && categories.length === 0">
              <td colspan="4" class="px-3 py-8 text-center text-[var(--color-fg)]0">暂无分类</td>
            </tr>
          </tbody>
        </table>
      </div>
    </section>

    <!-- Links -->
    <section>
      <h2 class="mb-4 text-xl font-medium text-[var(--color-fg)]">链接</h2>

      <form
        class="mb-6 glass-surface space-y-4 p-4"
        @submit.prevent="submitLinkForm"
      >
        <h3 class="text-sm font-medium text-[var(--color-fg-muted)]">
          {{ editingLinkId == null ? '新增链接' : `编辑链接 #${editingLinkId}` }}
        </h3>

        <div class="grid gap-4 sm:grid-cols-2">
          <label class="block text-sm text-[var(--color-fg-muted)]">
            名称 *
            <input
              v-model="linkForm.name"
              class="mt-1 w-full rounded-md border border-[var(--color-border)] bg-[var(--glass-panel-bg-strong)] px-3 py-2 text-[var(--color-fg)] outline-none focus:border-[var(--color-accent)]/50"
              required
            />
          </label>
          <label class="block text-sm text-[var(--color-fg-muted)]">
            URL *
            <input
              v-model="linkForm.url"
              type="url"
              class="mt-1 w-full rounded-md border border-[var(--color-border)] bg-[var(--glass-panel-bg-strong)] px-3 py-2 text-[var(--color-fg)] outline-none focus:border-[var(--color-accent)]/50"
              required
            />
          </label>
          <label class="block text-sm text-[var(--color-fg-muted)] sm:col-span-2">
            简介
            <input
              v-model="linkForm.description"
              class="mt-1 w-full rounded-md border border-[var(--color-border)] bg-[var(--glass-panel-bg-strong)] px-3 py-2 text-[var(--color-fg)] outline-none focus:border-[var(--color-accent)]/50"
            />
          </label>
          <label class="block text-sm text-[var(--color-fg-muted)]">
            分类 *
            <select
              v-model.number="linkForm.categoryId"
              class="mt-1 w-full rounded-md border border-[var(--color-border)] bg-[var(--glass-panel-bg-strong)] px-3 py-2 text-[var(--color-fg)] outline-none focus:border-[var(--color-accent)]/50"
              required
            >
              <option v-for="category in categories" :key="category.id" :value="category.id">
                {{ category.name }}
              </option>
            </select>
          </label>
          <label class="block text-sm text-[var(--color-fg-muted)]">
            排序
            <input
              v-model.number="linkForm.sort"
              type="number"
              class="mt-1 w-full rounded-md border border-[var(--color-border)] bg-[var(--glass-panel-bg-strong)] px-3 py-2 text-[var(--color-fg)] outline-none focus:border-[var(--color-accent)]/50"
            />
          </label>
          <label class="block text-sm text-[var(--color-fg-muted)] sm:col-span-2">
            图标 URL（可选）
            <input
              v-model="linkForm.icon"
              class="mt-1 w-full rounded-md border border-[var(--color-border)] bg-[var(--glass-panel-bg-strong)] px-3 py-2 text-[var(--color-fg)] outline-none focus:border-[var(--color-accent)]/50"
            />
          </label>
        </div>

        <p v-if="linkFormError" class="text-sm text-rose-300">{{ linkFormError }}</p>

        <div class="flex flex-wrap gap-3">
          <button
            type="submit"
            class="rounded-[var(--radius-sm)] bg-[var(--color-accent)] px-4 py-2 text-sm font-medium text-[#120c22] disabled:opacity-60"
            :disabled="savingLink || categories.length === 0"
          >
            {{ savingLink ? '保存中…' : editingLinkId == null ? '创建链接' : '更新链接' }}
          </button>
          <button
            v-if="editingLinkId != null"
            type="button"
            class="rounded-md border border-white/15 px-4 py-2 text-sm text-[var(--color-fg-muted)]"
            @click="resetLinkForm"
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
              class="border-b border-[var(--color-border)] text-[var(--color-fg)]"
            >
              <td class="px-3 py-3">
                <div class="font-medium text-[var(--color-fg)]">{{ link.name }}</div>
                <div class="text-xs text-[var(--color-fg)]0">{{ link.url }}</div>
              </td>
              <td class="px-3 py-3 text-[var(--color-fg-muted)]">{{ link.categoryName }}</td>
              <td class="px-3 py-3 text-[var(--color-fg-muted)]">{{ link.sort }}</td>
              <td class="px-3 py-3">
                <div class="flex gap-3">
                  <button
                    class="text-[var(--color-accent)] hover:underline"
                    type="button"
                    @click="startEditLink(link)"
                  >
                    编辑
                  </button>
                  <button
                    class="text-rose-300 hover:underline"
                    type="button"
                    @click="removeLink(link)"
                  >
                    删除
                  </button>
                </div>
              </td>
            </tr>
            <tr v-if="flatLinks.length === 0">
              <td colspan="4" class="px-3 py-8 text-center text-[var(--color-fg)]0">暂无有效链接</td>
            </tr>
          </tbody>
        </table>
      </div>
    </section>

    <!-- Trash -->
    <section class="mt-12">
      <h2 class="mb-4 text-xl font-medium text-[var(--color-fg)]">回收站</h2>
      <p class="mb-4 text-sm text-[var(--color-fg)]0">
        软删除的分类与链接会出现在这里。恢复链接前，其所属分类必须是 ACTIVE。
      </p>

      <div
        v-if="trashLoading"
        class="glass-surface px-4 py-6 text-[var(--color-fg-muted)]"
      >
        回收站加载中…
      </div>

      <div v-else class="space-y-8">
        <div>
          <h3 class="mb-3 text-sm font-medium text-[var(--color-fg-muted)]">已删除分类</h3>
          <div class="glass-surface overflow-x-auto">
            <table class="min-w-full text-left text-sm">
              <thead class="border-b border-[var(--color-border)] bg-[var(--glass-panel-bg-strong)] text-[var(--color-fg-muted)]">
                <tr>
                  <th class="px-3 py-3 font-medium">名称</th>
                  <th class="px-3 py-3 font-medium">排序</th>
                  <th class="px-3 py-3 font-medium">操作</th>
                </tr>
              </thead>
              <tbody>
                <tr
                  v-for="category in trashedCategories"
                  :key="category.id"
                  class="border-b border-[var(--color-border)] text-[var(--color-fg)]"
                >
                  <td class="px-3 py-3 font-medium text-[var(--color-fg)]">{{ category.name }}</td>
                  <td class="px-3 py-3 text-[var(--color-fg-muted)]">{{ category.sort }}</td>
                  <td class="px-3 py-3">
                    <button
                      class="text-[var(--color-accent)] hover:underline"
                      type="button"
                      @click="restoreCategoryItem(category)"
                    >
                      恢复
                    </button>
                  </td>
                </tr>
                <tr v-if="trashedCategories.length === 0">
                  <td colspan="3" class="px-3 py-6 text-center text-[var(--color-fg)]0">暂无已删除分类</td>
                </tr>
              </tbody>
            </table>
          </div>
        </div>

        <div>
          <h3 class="mb-3 text-sm font-medium text-[var(--color-fg-muted)]">已删除链接</h3>
          <div class="glass-surface overflow-x-auto">
            <table class="min-w-full text-left text-sm">
              <thead class="border-b border-[var(--color-border)] bg-[var(--glass-panel-bg-strong)] text-[var(--color-fg-muted)]">
                <tr>
                  <th class="px-3 py-3 font-medium">名称</th>
                  <th class="px-3 py-3 font-medium">分类</th>
                  <th class="px-3 py-3 font-medium">操作</th>
                </tr>
              </thead>
              <tbody>
                <tr
                  v-for="link in trashedLinks"
                  :key="link.id"
                  class="border-b border-[var(--color-border)] text-[var(--color-fg)]"
                >
                  <td class="px-3 py-3">
                    <div class="font-medium text-[var(--color-fg)]">{{ link.name }}</div>
                    <div class="text-xs text-[var(--color-fg)]0">{{ link.url }}</div>
                  </td>
                  <td class="px-3 py-3 text-[var(--color-fg-muted)]">
                    {{ link.categoryName }}
                    <span
                      v-if="link.categoryStatus !== 'ACTIVE'"
                      class="ml-2 text-xs text-amber-300"
                    >
                      (分类未恢复)
                    </span>
                  </td>
                  <td class="px-3 py-3">
                    <button
                      class="text-[var(--color-accent)] hover:underline disabled:cursor-not-allowed disabled:opacity-40"
                      type="button"
                      :disabled="link.categoryStatus !== 'ACTIVE'"
                      @click="restoreLinkItem(link)"
                    >
                      恢复
                    </button>
                  </td>
                </tr>
                <tr v-if="trashedLinks.length === 0">
                  <td colspan="3" class="px-3 py-6 text-center text-[var(--color-fg)]0">暂无已删除链接</td>
                </tr>
              </tbody>
            </table>
          </div>
        </div>
      </div>
    </section>
  </section>
</template>
