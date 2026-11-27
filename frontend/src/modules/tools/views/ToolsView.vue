<script setup lang="ts">
import { useI18n } from 'vue-i18n'
import { toolsCatalog } from '@/modules/tools/config/toolsCatalog'

const { t } = useI18n()
</script>

<template>
  <section class="page-shell">
    <div class="page-header">
      <div>
        <p class="page-kicker">{{ t('pages.tools.kicker') }}</p>
        <h1 class="page-title">{{ t('pages.tools.title') }}</h1>
        <p class="page-lead">
          {{ t('pages.tools.lead') }}
        </p>
      </div>
    </div>

    <ul class="grid gap-3 sm:grid-cols-2">
      <li v-for="tool in toolsCatalog" :key="tool.id">
        <RouterLink :to="tool.to" class="surface-card surface-card-link">
          <h2 class="item-title">{{ t(tool.titleKey) }}</h2>
          <p class="item-summary">{{ t(tool.descriptionKey) }}</p>
        </RouterLink>
      </li>
    </ul>
  </section>
</template>
