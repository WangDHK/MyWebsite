<script setup lang="ts">
import { computed } from 'vue'
import { RouterLink, useRoute } from 'vue-router'
import { useAuthStore } from '@/modules/auth/stores/auth'

defineProps<{
  sidebarOpen: boolean
}>()

const emit = defineEmits<{
  toggleSidebar: []
}>()

const authStore = useAuthStore()
const route = useRoute()

const adminActive = computed(
  () => route.path === '/admin' || route.path.endsWith('/admin'),
)

function logout() {
  authStore.logout()
}
</script>

<template>
  <header
    class="sticky top-0 z-40 border-b border-[var(--color-border)] bg-[color-mix(in_srgb,var(--color-bg-base)_88%,transparent)] backdrop-blur-md"
    style="height: var(--shell-topbar-h)"
  >
    <div class="flex h-full items-center justify-between gap-4 px-4 lg:px-6">
      <div class="flex items-center gap-3">
        <button
          type="button"
          class="inline-flex h-9 w-9 items-center justify-center rounded-[var(--radius-sm)] border border-[var(--color-border)] text-[var(--color-fg-muted)] transition hover:border-[var(--color-accent)]/40 hover:text-[var(--color-fg)] lg:hidden"
          :aria-expanded="sidebarOpen"
          aria-label="Toggle navigation"
          @click="emit('toggleSidebar')"
        >
          <span class="sr-only">Menu</span>
          <svg width="18" height="18" viewBox="0 0 24 24" fill="none" aria-hidden="true">
            <path
              d="M4 7h16M4 12h16M4 17h16"
              stroke="currentColor"
              stroke-width="1.75"
              stroke-linecap="round"
            />
          </svg>
        </button>
        <RouterLink
          to="/"
          class="font-display text-sm font-semibold tracking-wide text-[var(--color-fg)] transition hover:text-[var(--color-accent)]"
        >
          Jasper Platform
        </RouterLink>
      </div>

      <nav class="flex items-center gap-4 text-sm">
        <RouterLink
          to="/desk"
          class="text-[var(--color-fg-muted)] transition hover:text-[var(--color-fg)]"
          exact-active-class="!text-[var(--color-accent)]"
        >
          Desk
        </RouterLink>
        <RouterLink
          v-if="authStore.isLoggedIn"
          to="/admin"
          class="text-[var(--color-fg-muted)] transition hover:text-[var(--color-fg)]"
          :class="{ '!text-[var(--color-accent)]': adminActive }"
        >
          Admin
        </RouterLink>
        <RouterLink
          v-if="!authStore.isLoggedIn"
          to="/login"
          class="text-[var(--color-fg-muted)] transition hover:text-[var(--color-fg)]"
          exact-active-class="!text-[var(--color-accent)]"
        >
          Login
        </RouterLink>
        <button
          v-else
          type="button"
          class="text-[var(--color-fg-muted)] transition hover:text-[var(--color-fg)]"
          @click="logout"
        >
          Logout
        </button>
      </nav>
    </div>
  </header>
</template>
