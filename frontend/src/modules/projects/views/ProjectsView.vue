<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useI18n } from 'vue-i18n'
import { useAuthStore } from '@/modules/auth/stores/auth'
import { fetchProjects } from '@/modules/projects/services/projectService'
import type { ProjectItem } from '@/modules/projects/types/project'

const { t } = useI18n()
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
  <section class="page-shell">
    <div class="page-header">
      <div>
        <p class="page-kicker">{{ t('pages.projects.kicker') }}</p>
        <h1 class="page-title">{{ t('pages.projects.title') }}</h1>
        <p class="page-lead">{{ t('pages.projects.lead') }}</p>
      </div>
      <RouterLink v-if="authStore.isLoggedIn" to="/projects/admin" class="page-admin-link">
        {{ t('common.manageLink') }}
      </RouterLink>
    </div>

    <div v-if="loading" class="state-box">{{ t('common.loading') }}</div>
    <div v-else-if="error" class="state-box state-box-error">{{ error }}</div>

    <ul v-else class="space-y-4">
      <li v-for="project in projects" :key="project.id" class="surface-card">
        <h2 class="item-title">{{ project.title }}</h2>
        <p class="item-summary">{{ project.summary || '暂无简介' }}</p>
        <div class="mt-3 flex flex-wrap gap-4">
          <a
            v-if="project.url"
            :href="project.url"
            target="_blank"
            rel="noopener noreferrer"
            class="item-action"
          >
            访问站点 ↗
          </a>
          <a
            v-if="project.repoUrl"
            :href="project.repoUrl"
            target="_blank"
            rel="noopener noreferrer"
            class="item-action item-action-muted"
          >
            仓库 ↗
          </a>
        </div>
      </li>

      <li v-if="projects.length === 0" class="state-box state-box-empty">暂无项目</li>
    </ul>
  </section>
</template>
