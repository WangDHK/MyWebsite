<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useI18n } from 'vue-i18n'
import { useAuthStore } from '@/modules/auth/stores/auth'
import { fetchNavigationTree } from '@/modules/navigation/services/navigationService'
import type { NavigationCategory } from '@/modules/navigation/types/navigation'

const { t } = useI18n()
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
  <section class="page-shell">
    <div class="page-header">
      <div>
        <p class="page-kicker">{{ t('pages.navigation.kicker') }}</p>
        <h1 class="page-title">{{ t('pages.navigation.title') }}</h1>
        <p class="page-lead">{{ t('pages.navigation.lead') }}</p>
      </div>
      <RouterLink v-if="authStore.isLoggedIn" to="/navigation/admin" class="page-admin-link">
        {{ t('common.manageLinks') }}
      </RouterLink>
    </div>

    <label class="field-label">
      搜索
      <input
        v-model="keyword"
        type="search"
        placeholder="按名称或简介过滤"
        class="field-input"
      />
    </label>

    <div v-if="loading" class="state-box">加载中…</div>
    <div v-else-if="error" class="state-box state-box-error">{{ error }}</div>

    <div v-else class="space-y-10">
      <section v-for="category in filteredCategories" :key="category.id">
        <h2 class="section-heading">{{ category.name }}</h2>
        <ul class="grid gap-3 sm:grid-cols-2">
          <li v-for="link in category.links" :key="link.id">
            <a
              :href="link.url"
              target="_blank"
              rel="noopener noreferrer"
              class="surface-card surface-card-link"
            >
              <div class="flex items-start justify-between gap-3">
                <div>
                  <h3 class="item-title">{{ link.name }}</h3>
                  <p class="item-summary">{{ link.description || '暂无简介' }}</p>
                </div>
                <span class="shrink-0 text-[var(--color-fg-muted)]" aria-hidden="true">↗</span>
              </div>
            </a>
          </li>
        </ul>
        <p v-if="category.links.length === 0" class="state-box state-box-empty mt-3">
          该分类下暂无链接
        </p>
      </section>

      <p v-if="categories.length === 0" class="state-box state-box-empty">暂无导航分类</p>
      <p v-else-if="filteredCategories.length === 0" class="state-box state-box-empty">
        没有匹配「{{ keyword.trim() }}」的链接
      </p>
    </div>
  </section>
</template>
