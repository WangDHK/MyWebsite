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
  <section class="mx-auto max-w-3xl px-4 py-12">
    <div class="mb-10 flex flex-wrap items-end justify-between gap-4">
      <div>
        <p class="mb-2 text-sm tracking-wide text-teal-300/80">Resources</p>
        <h1 class="mb-3 text-3xl font-semibold tracking-tight text-zinc-50">技术资源</h1>
        <p class="max-w-xl text-zinc-400">
          公开只读列表。数据来自 MySQL，经 REST API 返回。
        </p>
      </div>
      <RouterLink
        v-if="authStore.isLoggedIn"
        to="/resources/admin"
        class="text-sm text-teal-300 hover:underline"
      >
        管理资源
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

    <div v-else class="space-y-10">
      <section v-for="group in grouped" :key="group.category">
        <h2 class="mb-4 text-sm font-medium tracking-wide text-zinc-400">
          {{ group.category }}
        </h2>
        <ul class="space-y-3">
          <li
            v-for="item in group.items"
            :key="item.id"
            class="rounded-lg border border-white/10 bg-zinc-900/60 px-4 py-4"
          >
            <div class="flex flex-wrap items-start justify-between gap-3">
              <div class="min-w-0 flex-1">
                <h3 class="text-lg font-medium text-zinc-100">{{ item.title }}</h3>
                <p class="mt-2 text-sm text-zinc-400">
                  {{ item.summary || '暂无简介' }}
                </p>
                <a
                  v-if="item.url"
                  :href="item.url"
                  target="_blank"
                  rel="noopener noreferrer"
                  class="mt-3 inline-block text-sm text-teal-300 hover:underline"
                >
                  打开资源 ↗
                </a>
              </div>
              <span
                class="shrink-0 rounded-md border border-teal-400/30 bg-teal-400/10 px-2 py-1 text-xs text-teal-200"
              >
                {{ item.status }}
              </span>
            </div>
          </li>
        </ul>
      </section>

      <div
        v-if="resources.length === 0"
        class="rounded-lg border border-dashed border-white/15 px-4 py-8 text-center text-zinc-500"
      >
        暂无资源
      </div>
    </div>
  </section>
</template>
