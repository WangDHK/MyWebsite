<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useAuthStore } from '@/modules/auth/stores/auth'
import { fetchResources } from '@/modules/resources/services/resourceService'
import type { ResourceItem } from '@/modules/resources/types/resource'

const authStore = useAuthStore()
const resources = ref<ResourceItem[]>([])
const loading = ref(false)
const error = ref<string | null>(null)

const grouped = computed(() => {
  const map = new Map<string, ResourceItem[]>()
  for (const item of resources.value) {
    const key = item.category?.trim() || '未分类'
    const list = map.get(key) ?? []
    list.push(item)
    map.set(key, list)
  }
  return Array.from(map.entries()).map(([category, items]) => ({ category, items }))
})

onMounted(async () => {
  loading.value = true
  error.value = null
  try {
    resources.value = await fetchResources()
  } catch (e) {
    error.value = e instanceof Error ? e.message : 'Failed to load resources'
    resources.value = []
  } finally {
    loading.value = false
  }
})
</script>

<template>
  <section class="page-shell">
    <div class="page-header">
      <div>
        <p class="page-kicker">Resources</p>
        <h1 class="page-title">技术资源</h1>
        <p class="page-lead">公开只读列表。数据来自 MySQL，经 REST API 返回。</p>
      </div>
      <RouterLink v-if="authStore.isLoggedIn" to="/resources/admin" class="page-admin-link">
        管理资源
      </RouterLink>
    </div>

    <div v-if="loading" class="state-box">加载中…</div>
    <div v-else-if="error" class="state-box state-box-error">{{ error }}</div>

    <div v-else class="space-y-10">
      <section v-for="group in grouped" :key="group.category">
        <h2 class="section-label">{{ group.category }}</h2>
        <ul class="space-y-3">
          <li v-for="item in group.items" :key="item.id" class="surface-card">
            <h3 class="item-title">{{ item.title }}</h3>
            <p class="item-summary">{{ item.summary || '暂无简介' }}</p>
            <a
              v-if="item.url"
              :href="item.url"
              target="_blank"
              rel="noopener noreferrer"
              class="item-action"
            >
              打开资源 ↗
            </a>
          </li>
        </ul>
      </section>

      <div v-if="resources.length === 0" class="state-box state-box-empty">暂无资源</div>
    </div>
  </section>
</template>
