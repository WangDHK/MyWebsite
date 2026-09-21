<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useAuthStore } from '@/modules/auth/stores/auth'
import { fetchProjects } from '@/modules/projects/services/projectService'
import type { ProjectItem } from '@/modules/projects/types/project'

const authStore = useAuthStore()
const projects = ref<ProjectItem[]>([])
const loading = ref(false)
const error = ref<string | null>(null)

onMounted(async () => {
  loading.value = true
  error.value = null
  try {
    projects.value = await fetchProjects()
  } catch (e) {
    error.value = e instanceof Error ? e.message : 'Failed to load projects'
    projects.value = []
  } finally {
    loading.value = false
  }
})
</script>

<template>
  <section class="mx-auto max-w-3xl px-4 py-12">
    <div class="mb-10 flex flex-wrap items-end justify-between gap-4">
      <div>
        <p class="mb-2 text-sm tracking-wide text-teal-300/80">Projects</p>
        <h1 class="mb-3 text-3xl font-semibold tracking-tight text-zinc-50">个人项目</h1>
        <p class="max-w-xl text-zinc-400">
          公开只读列表。数据来自 MySQL，经 REST API 返回。
        </p>
      </div>
      <RouterLink
        v-if="authStore.isLoggedIn"
        to="/projects/admin"
        class="text-sm text-teal-300 hover:underline"
      >
        管理项目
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
        v-for="project in projects"
        :key="project.id"
        class="rounded-lg border border-white/10 bg-zinc-900/60 px-4 py-5"
      >
        <div class="flex flex-wrap items-start justify-between gap-3">
          <div class="min-w-0 flex-1">
            <h2 class="text-lg font-medium text-zinc-100">{{ project.title }}</h2>
            <p class="mt-2 text-sm text-zinc-400">
              {{ project.summary || '暂无简介' }}
            </p>
            <div class="mt-3 flex flex-wrap gap-3 text-sm">
              <a
                v-if="project.url"
                :href="project.url"
                target="_blank"
                rel="noopener noreferrer"
                class="text-teal-300 hover:underline"
              >
                访问站点 ↗
              </a>
              <a
                v-if="project.repoUrl"
                :href="project.repoUrl"
                target="_blank"
                rel="noopener noreferrer"
                class="text-zinc-400 hover:text-zinc-200 hover:underline"
              >
                仓库 ↗
              </a>
            </div>
          </div>
          <span
            class="shrink-0 rounded-md border border-teal-400/30 bg-teal-400/10 px-2 py-1 text-xs text-teal-200"
          >
            {{ project.status }}
          </span>
        </div>
      </li>

      <li
        v-if="projects.length === 0"
        class="rounded-lg border border-dashed border-white/15 px-4 py-8 text-center text-zinc-500"
      >
        暂无项目
      </li>
    </ul>
  </section>
</template>
