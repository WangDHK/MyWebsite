<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import axios from 'axios'
import {
  createProject,
  deleteProject,
  fetchProjects,
  fetchTrashedProjects,
  restoreProject,
  updateProject,
} from '@/modules/projects/services/projectService'
import type { ProjectItem, ProjectWritePayload } from '@/modules/projects/types/project'

const projects = ref<ProjectItem[]>([])
const trashedProjects = ref<ProjectItem[]>([])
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
  repoUrl: '',
  coverUrl: '',
  sort: 1,
})

function axiosMessage(e: unknown, fallback: string): string {
  if (axios.isAxiosError(e)) {
    const message = (e.response?.data as { message?: string } | undefined)?.message
    return message ?? e.message
  }
  return e instanceof Error ? e.message : fallback
}

async function loadProjects() {
  loading.value = true
  error.value = null
  try {
    projects.value = await fetchProjects()
  } catch (e) {
    error.value = axiosMessage(e, 'Failed to load projects')
    projects.value = []
  } finally {
    loading.value = false
  }
}

async function loadTrash() {
  trashLoading.value = true
  try {
    trashedProjects.value = await fetchTrashedProjects()
  } catch (e) {
    error.value = axiosMessage(e, '加载回收站失败')
    trashedProjects.value = []
  } finally {
    trashLoading.value = false
  }
}

async function refreshAll() {
  await Promise.all([loadProjects(), loadTrash()])
}

function resetForm() {
  editingId.value = null
  form.title = ''
  form.summary = ''
  form.url = ''
  form.repoUrl = ''
  form.coverUrl = ''
  form.sort = 1
  formError.value = null
}

function startEdit(project: ProjectItem) {
  editingId.value = project.id
  form.title = project.title
  form.summary = project.summary ?? ''
  form.url = project.url ?? ''
  form.repoUrl = project.repoUrl ?? ''
  form.coverUrl = project.coverUrl ?? ''
  form.sort = project.sort
  formError.value = null
}

function toPayload(): ProjectWritePayload {
  return {
    title: form.title.trim(),
    summary: form.summary.trim() || null,
    url: form.url.trim() || null,
    repoUrl: form.repoUrl.trim() || null,
    coverUrl: form.coverUrl.trim() || null,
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
      await createProject(payload)
    } else {
      await updateProject(editingId.value, payload)
    }
    resetForm()
    await refreshAll()
  } catch (e) {
    formError.value = axiosMessage(e, '保存失败')
  } finally {
    saving.value = false
  }
}

async function removeProject(project: ProjectItem) {
  const confirmed = window.confirm(`确认软删除「${project.title}」？可在回收站恢复。`)
  if (!confirmed) {
    return
  }
  try {
    await deleteProject(project.id)
    if (editingId.value === project.id) {
      resetForm()
    }
    await refreshAll()
  } catch (e) {
    error.value = axiosMessage(e, '删除失败')
  }
}

async function restoreProjectItem(project: ProjectItem) {
  try {
    await restoreProject(project.id)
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
        <p class="mb-2 text-sm tracking-wide text-teal-300/80">Projects Admin</p>
        <h1 class="text-3xl font-semibold tracking-tight text-zinc-50">项目管理</h1>
        <p class="mt-2 max-w-xl text-sm text-zinc-400">
          项目 CRUD。写接口需 JWT；删除进回收站，可恢复。公开列表只显示 ACTIVE。
        </p>
      </div>
      <div class="flex flex-wrap gap-4 text-sm">
        <RouterLink to="/admin" class="text-teal-300 hover:underline">管理中心</RouterLink>
        <RouterLink to="/projects" class="text-zinc-400 hover:underline">返回公开项目</RouterLink>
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
        {{ editingId == null ? '新增项目' : `编辑项目 #${editingId}` }}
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
          站点 URL
          <input
            v-model="form.url"
            type="url"
            class="mt-1 w-full rounded-md border border-white/10 bg-zinc-950 px-3 py-2 text-zinc-100 outline-none focus:border-teal-400/50"
          />
        </label>
        <label class="block text-sm text-zinc-300">
          仓库 URL
          <input
            v-model="form.repoUrl"
            type="url"
            class="mt-1 w-full rounded-md border border-white/10 bg-zinc-950 px-3 py-2 text-zinc-100 outline-none focus:border-teal-400/50"
          />
        </label>
        <label class="block text-sm text-zinc-300">
          封面 URL
          <input
            v-model="form.coverUrl"
            class="mt-1 w-full rounded-md border border-white/10 bg-zinc-950 px-3 py-2 text-zinc-100 outline-none focus:border-teal-400/50"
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
          {{ saving ? '保存中…' : editingId == null ? '创建项目' : '更新项目' }}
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
            <th class="px-3 py-3 font-medium">排序</th>
            <th class="px-3 py-3 font-medium">链接</th>
            <th class="px-3 py-3 font-medium">操作</th>
          </tr>
        </thead>
        <tbody>
          <tr
            v-for="project in projects"
            :key="project.id"
            class="border-b border-white/5 text-zinc-200"
          >
            <td class="px-3 py-3">
              <div class="font-medium text-zinc-100">{{ project.title }}</div>
              <div class="mt-1 max-w-md truncate text-xs text-zinc-500">
                {{ project.summary || '暂无简介' }}
              </div>
            </td>
            <td class="px-3 py-3 text-zinc-400">{{ project.sort }}</td>
            <td class="px-3 py-3">
              <div class="flex flex-col gap-1 text-xs">
                <a
                  v-if="project.url"
                  :href="project.url"
                  target="_blank"
                  rel="noopener noreferrer"
                  class="text-teal-300 hover:underline"
                >
                  站点
                </a>
                <a
                  v-if="project.repoUrl"
                  :href="project.repoUrl"
                  target="_blank"
                  rel="noopener noreferrer"
                  class="text-zinc-400 hover:underline"
                >
                  仓库
                </a>
                <span v-if="!project.url && !project.repoUrl" class="text-zinc-600">—</span>
              </div>
            </td>
            <td class="px-3 py-3">
              <div class="flex gap-3">
                <button
                  class="text-teal-300 hover:underline"
                  type="button"
                  @click="startEdit(project)"
                >
                  编辑
                </button>
                <button
                  class="text-rose-300 hover:underline"
                  type="button"
                  @click="removeProject(project)"
                >
                  删除
                </button>
              </div>
            </td>
          </tr>
          <tr v-if="projects.length === 0">
            <td colspan="4" class="px-3 py-8 text-center text-zinc-500">暂无有效项目</td>
          </tr>
        </tbody>
      </table>
    </div>

    <section class="mt-12">
      <h2 class="mb-4 text-xl font-medium text-zinc-100">回收站</h2>
      <p class="mb-4 text-sm text-zinc-500">软删除的项目会出现在这里，恢复后重新出现在公开列表。</p>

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
              <th class="px-3 py-3 font-medium">排序</th>
              <th class="px-3 py-3 font-medium">操作</th>
            </tr>
          </thead>
          <tbody>
            <tr
              v-for="project in trashedProjects"
              :key="project.id"
              class="border-b border-white/5 text-zinc-200"
            >
              <td class="px-3 py-3">
                <div class="font-medium text-zinc-100">{{ project.title }}</div>
                <div class="mt-1 max-w-md truncate text-xs text-zinc-500">
                  {{ project.summary || '暂无简介' }}
                </div>
              </td>
              <td class="px-3 py-3 text-zinc-400">{{ project.sort }}</td>
              <td class="px-3 py-3">
                <button
                  class="text-teal-300 hover:underline"
                  type="button"
                  @click="restoreProjectItem(project)"
                >
                  恢复
                </button>
              </td>
            </tr>
            <tr v-if="trashedProjects.length === 0">
              <td colspan="3" class="px-3 py-6 text-center text-zinc-500">暂无已删除项目</td>
            </tr>
          </tbody>
        </table>
      </div>
    </section>
  </section>
</template>
