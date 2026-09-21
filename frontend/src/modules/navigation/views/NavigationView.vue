<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useAuthStore } from '@/modules/auth/stores/auth'
import { fetchNavigationTree } from '@/modules/navigation/services/navigationService'
import type { NavigationCategory } from '@/modules/navigation/types/navigation'

const authStore = useAuthStore()
const categories = ref<NavigationCategory[]>([])
const keyword = ref('')
const loading = ref(false)
const error = ref<string | null>(null)

const filteredCategories = computed(() => {
  const query = keyword.value.trim().toLowerCase()
  if (!query) {
    return categories.value
  }

  return categories.value
    .map((category) => ({
      ...category,
      links: category.links.filter((link) => {
        const name = link.name.toLowerCase()
        const description = (link.description ?? '').toLowerCase()
        return name.includes(query) || description.includes(query)
      }),
    }))
    .filter((category) => category.links.length > 0)
})

onMounted(async () => {
  loading.value = true
  error.value = null
  try {
    const tree = await fetchNavigationTree()
    categories.value = tree.categories
  } catch (e) {
    error.value = e instanceof Error ? e.message : 'Failed to load navigation'
    categories.value = []
  } finally {
    loading.value = false
  }
})
</script>

<template>
  <section class="mx-auto max-w-3xl px-4 py-12">
    <div class="mb-10 flex flex-wrap items-end justify-between gap-4">
      <div>
        <p class="mb-2 text-sm tracking-wide text-teal-300/80">Navigation</p>
        <h1 class="mb-3 text-3xl font-semibold tracking-tight text-zinc-50">常用导航</h1>
        <p class="max-w-xl text-zinc-400">
          按分类浏览链接。数据来自 MySQL，经 REST API 返回。
        </p>
      </div>
      <RouterLink
        v-if="authStore.isLoggedIn"
        to="/navigation/admin"
        class="text-sm text-teal-300 hover:underline"
      >
        管理链接
      </RouterLink>
    </div>

    <label class="mb-8 block text-sm text-zinc-300">
      搜索
      <input
        v-model="keyword"
        type="search"
        placeholder="按名称或简介过滤"
        class="mt-1 w-full rounded-md border border-white/10 bg-zinc-950 px-3 py-2 text-zinc-100 outline-none placeholder:text-zinc-600 focus:border-teal-400/50"
      />
    </label>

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
      <section v-for="category in filteredCategories" :key="category.id">
        <h2 class="mb-4 text-lg font-medium text-zinc-100">{{ category.name }}</h2>
        <ul class="grid gap-3 sm:grid-cols-2">
          <li v-for="link in category.links" :key="link.id">
            <a
              :href="link.url"
              target="_blank"
              rel="noopener noreferrer"
              class="block rounded-lg border border-white/10 bg-zinc-900/60 px-4 py-4 transition hover:border-teal-400/40 hover:bg-zinc-900"
            >
              <div class="flex items-start justify-between gap-3">
                <div>
                  <h3 class="font-medium text-zinc-100">{{ link.name }}</h3>
                  <p class="mt-1 text-sm text-zinc-400">
                    {{ link.description || '暂无简介' }}
                  </p>
                </div>
                <span class="shrink-0 text-zinc-500" aria-hidden="true">↗</span>
              </div>
            </a>
          </li>
        </ul>
        <p
          v-if="category.links.length === 0"
          class="rounded-lg border border-dashed border-white/15 px-4 py-6 text-sm text-zinc-500"
        >
          该分类下暂无链接
        </p>
      </section>

      <p
        v-if="categories.length === 0"
        class="rounded-lg border border-dashed border-white/15 px-4 py-8 text-center text-zinc-500"
      >
        暂无导航分类
      </p>
      <p
        v-else-if="filteredCategories.length === 0"
        class="rounded-lg border border-dashed border-white/15 px-4 py-8 text-center text-zinc-500"
      >
        没有匹配「{{ keyword.trim() }}」的链接
      </p>
    </div>
  </section>
</template>
