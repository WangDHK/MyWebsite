<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useI18n } from 'vue-i18n'
import { useAuthStore } from '@/modules/auth/stores/auth'
import { fetchShares } from '@/modules/share/services/shareService'
import type { ShareItem } from '@/modules/share/types/share'

const { t } = useI18n()
const authStore = useAuthStore()
const shares = ref<ShareItem[]>([])
const loading = ref(false)
const error = ref<string | null>(null)

onMounted(async () => {
  loading.value = true
  error.value = null
  try {
    shares.value = await fetchShares()
  } catch (e) {
    error.value = e instanceof Error ? e.message : 'Failed to load shares'
    shares.value = []
  } finally {
    loading.value = false
  }
})
</script>

<template>
  <section class="page-shell">
    <div class="page-header">
      <div>
        <p class="page-kicker">{{ t('pages.share.kicker') }}</p>
        <h1 class="page-title">{{ t('pages.share.title') }}</h1>
        <p class="page-lead">{{ t('pages.share.lead') }}</p>
      </div>
      <RouterLink v-if="authStore.isLoggedIn" to="/share/admin" class="page-admin-link">
        {{ t('common.manageLink') }}
      </RouterLink>
    </div>

    <div v-if="loading" class="state-box">{{ t('common.loading') }}</div>
    <div v-else-if="error" class="state-box state-box-error">{{ error }}</div>

    <ul v-else class="space-y-4">
      <li v-for="item in shares" :key="item.id" class="surface-card">
        <div class="flex flex-wrap items-center gap-2">
          <h2 class="item-title">{{ item.title }}</h2>
          <span v-if="item.source" class="item-meta">{{ item.source }}</span>
        </div>
        <p class="item-summary">{{ item.summary || '暂无简介' }}</p>
        <a
          v-if="item.url"
          :href="item.url"
          target="_blank"
          rel="noopener noreferrer"
          class="item-action"
        >
          打开链接 ↗
        </a>
      </li>

      <li v-if="shares.length === 0" class="state-box state-box-empty">暂无分享</li>
    </ul>
  </section>
</template>
