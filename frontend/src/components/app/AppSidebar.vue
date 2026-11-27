<script setup lang="ts">
import { RouterLink, useRoute } from 'vue-router'
import { useI18n } from 'vue-i18n'
import { isNavActive, sidebarNav } from '@/config/nav'

defineProps<{
  open: boolean
}>()

const emit = defineEmits<{
  navigate: []
}>()

const { t } = useI18n()
const route = useRoute()
</script>

<template>
  <div
    v-if="open"
    class="fixed inset-0 z-30 bg-black/55 backdrop-blur-sm lg:hidden"
    aria-hidden="true"
    @click="emit('navigate')"
  />

  <aside
    class="shell-sidebar fixed top-[var(--shell-topbar-h)] bottom-0 left-0 z-40 w-[var(--shell-sidebar-w)] transition-transform duration-200 lg:translate-x-0"
    :class="open ? 'translate-x-0' : '-translate-x-full'"
  >
    <nav class="flex h-full flex-col gap-1 overflow-y-auto p-3" :aria-label="t('shell.modules')">
      <p
        class="mb-2 px-3 pt-2 text-[0.65rem] font-medium tracking-[0.14em] text-[var(--color-fg-muted)] uppercase"
      >
        {{ t('shell.modules') }}
      </p>
      <RouterLink
        v-for="item in sidebarNav"
        :key="item.to"
        :to="item.to"
        class="shell-nav-link px-3 py-2 text-sm"
        :class="{ 'is-active': isNavActive(route.path, item) }"
        @click="emit('navigate')"
      >
        {{ t(item.labelKey) }}
      </RouterLink>
    </nav>
  </aside>
</template>
