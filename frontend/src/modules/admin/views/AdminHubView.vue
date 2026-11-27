<script setup lang="ts">
import { useI18n } from 'vue-i18n'

const { t } = useI18n()

const modules = [
  {
    titleKey: 'nav.navigation',
    descriptionKey: 'admin.modules.navigation',
    to: '/navigation/admin',
    publicTo: '/navigation',
  },
  {
    titleKey: 'nav.projects',
    descriptionKey: 'admin.modules.projects',
    to: '/projects/admin',
    publicTo: '/projects',
  },
  {
    titleKey: 'nav.resources',
    descriptionKey: 'admin.modules.resources',
    to: '/resources/admin',
    publicTo: '/resources',
  },
  {
    titleKey: 'nav.share',
    descriptionKey: 'admin.modules.share',
    to: '/share/admin',
    publicTo: '/share',
  },
  {
    titleKey: 'nav.bookmarks',
    descriptionKey: 'admin.modules.bookmarks',
    to: '/bookmarks/admin',
    publicTo: '/bookmarks',
  },
  {
    titleKey: 'nav.notes',
    descriptionKey: 'admin.modules.notes',
    to: '/notes/admin',
    publicTo: '/notes',
  },
  {
    titleKey: 'nav.about',
    descriptionKey: 'admin.modules.about',
    to: '/about/admin',
    publicTo: '/about',
  },
] as const
</script>

<template>
  <section class="page-shell">
    <p class="page-kicker">{{ t('admin.kicker') }}</p>
    <h1 class="page-title">{{ t('admin.title') }}</h1>
    <p class="page-lead mb-10">
      {{ t('admin.lead') }}
    </p>

    <ul class="space-y-3">
      <li v-for="item in modules" :key="item.to" class="surface-card">
        <div class="flex flex-wrap items-start justify-between gap-3">
          <div class="min-w-0 flex-1">
            <h2 class="item-title">{{ t(item.titleKey) }}</h2>
            <p class="item-summary">{{ t(item.descriptionKey) }}</p>
          </div>
          <div class="flex flex-wrap gap-2">
            <RouterLink
              :to="item.publicTo"
              class="rounded-[var(--radius-sm)] border border-[var(--color-border)] px-3 py-1.5 text-sm text-[var(--color-fg-muted)] transition hover:text-[var(--color-fg)]"
            >
              {{ t('admin.openPublic') }}
            </RouterLink>
            <RouterLink
              :to="item.to"
              class="rounded-[var(--radius-sm)] bg-[var(--color-accent)] px-3 py-1.5 text-sm font-medium text-[#120c22] transition hover:brightness-110"
            >
              {{ t('admin.manage') }}
            </RouterLink>
          </div>
        </div>
      </li>
    </ul>
  </section>
</template>
