<script setup lang="ts">
import { computed } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import { useI18n } from 'vue-i18n'
import { useAuthStore } from '@/modules/auth/stores/auth'
import ThemeToggle from '@/components/app/ThemeToggle.vue'
import LocaleToggle from '@/components/app/LocaleToggle.vue'

defineProps<{
  sidebarOpen: boolean
}>()

const emit = defineEmits<{
  toggleSidebar: []
}>()

const { t } = useI18n()
const authStore = useAuthStore()
const route = useRoute()
const router = useRouter()

const adminActive = computed(
  () => route.path === '/admin' || route.path.endsWith('/admin'),
)

const homeActive = computed(() => route.path === '/')

function logout() {
  authStore.logout()
  void router.push('/')
}
</script>

<template>
  <header class="shell-topbar sticky top-0 z-40" style="height: var(--shell-topbar-h)">
    <div class="flex h-full items-center justify-between gap-4 px-4 lg:px-6">
      <div class="flex items-center gap-3">
        <button
          type="button"
          class="inline-flex h-9 w-9 items-center justify-center rounded-[var(--radius-sm)] border border-[var(--color-border)] bg-[var(--glass-panel-bg)] text-[var(--color-fg-muted)] transition hover:border-[var(--color-accent)]/40 hover:text-[var(--color-fg)] lg:hidden"
          :aria-expanded="sidebarOpen"
          :aria-label="t('shell.menu')"
          @click="emit('toggleSidebar')"
        >
          <span class="sr-only">{{ t('shell.menu') }}</span>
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
          style="text-shadow: 0 1px 12px rgba(0, 0, 0, 0.4)"
        >
          {{ t('shell.brand') }}
        </RouterLink>
      </div>

      <nav class="flex items-center gap-2 text-sm sm:gap-3">
        <LocaleToggle />
        <ThemeToggle
          button-class="inline-flex h-9 w-9 items-center justify-center rounded-[var(--radius-sm)] border border-[var(--color-border)] bg-[var(--glass-panel-bg)] text-[var(--color-fg-muted)] transition hover:border-[var(--color-accent)]/40 hover:text-[var(--color-fg)]"
        />
        <RouterLink
          to="/"
          class="text-[var(--color-fg-muted)] transition hover:text-[var(--color-fg)]"
          :class="{ '!text-[var(--color-accent)]': homeActive }"
        >
          {{ t('shell.home') }}
        </RouterLink>
        <RouterLink
          v-if="authStore.isLoggedIn"
          to="/admin"
          class="text-[var(--color-fg-muted)] transition hover:text-[var(--color-fg)]"
          :class="{ '!text-[var(--color-accent)]': adminActive }"
        >
          {{ t('shell.admin') }}
        </RouterLink>
        <RouterLink
          v-if="!authStore.isLoggedIn"
          to="/login"
          class="text-[var(--color-fg-muted)] transition hover:text-[var(--color-fg)]"
          exact-active-class="!text-[var(--color-accent)]"
        >
          {{ t('shell.login') }}
        </RouterLink>
        <button
          v-else
          type="button"
          class="text-[var(--color-fg-muted)] transition hover:text-[var(--color-fg)]"
          @click="logout"
        >
          {{ t('shell.logout') }}
        </button>
      </nav>
    </div>
  </header>
</template>
