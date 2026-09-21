<script setup lang="ts">
import { RouterLink, useRoute } from 'vue-router'
import { isNavActive, sidebarNav } from '@/config/nav'

defineProps<{
  open: boolean
}>()

const emit = defineEmits<{
  navigate: []
}>()

const route = useRoute()
</script>

<template>
  <!-- Mobile backdrop -->
  <div
    v-if="open"
    class="fixed inset-0 z-30 bg-black/50 lg:hidden"
    aria-hidden="true"
    @click="emit('navigate')"
  />

  <aside
    class="fixed top-[var(--shell-topbar-h)] bottom-0 left-0 z-40 w-[var(--shell-sidebar-w)] border-r border-[var(--color-border)] bg-[var(--color-bg-elevated)] transition-transform duration-200 lg:translate-x-0"
    :class="open ? 'translate-x-0' : '-translate-x-full'"
  >
    <nav class="flex h-full flex-col gap-1 overflow-y-auto p-3" aria-label="Primary">
      <p class="mb-2 px-3 pt-2 text-[0.65rem] font-medium tracking-[0.14em] text-[var(--color-fg-muted)] uppercase">
        Modules
      </p>
      <RouterLink
        v-for="item in sidebarNav"
        :key="item.to"
        :to="item.to"
        class="rounded-[var(--radius-sm)] px-3 py-2 text-sm text-[var(--color-fg-muted)] transition hover:bg-[var(--color-bg-muted)] hover:text-[var(--color-fg)]"
        :class="{
          'bg-[var(--color-accent-soft)] text-[var(--color-accent)]': isNavActive(route.path, item),
        }"
        @click="emit('navigate')"
      >
        {{ item.label }}
      </RouterLink>
    </nav>
  </aside>
</template>
