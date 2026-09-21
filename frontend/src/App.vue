<script setup lang="ts">
import { computed } from 'vue'
import { RouterLink, RouterView, useRoute } from 'vue-router'
import { useAuthStore } from '@/modules/auth/stores/auth'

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
  <div class="min-h-screen">
    <header class="border-b border-white/10 px-4 py-4">
      <div class="mx-auto flex max-w-3xl items-center justify-between gap-4">
        <RouterLink to="/" class="text-sm font-semibold tracking-wide text-zinc-100">
          Jasper Platform
        </RouterLink>
        <nav class="flex flex-wrap items-center gap-4 text-sm">
          <RouterLink
            to="/"
            class="text-zinc-400 transition hover:text-zinc-100"
            exact-active-class="!text-teal-300"
          >
            Home
          </RouterLink>
          <RouterLink
            to="/navigation"
            class="text-zinc-400 transition hover:text-zinc-100"
            exact-active-class="!text-teal-300"
          >
            Navigation
          </RouterLink>
          <RouterLink
            to="/projects"
            class="text-zinc-400 transition hover:text-zinc-100"
            exact-active-class="!text-teal-300"
          >
            Projects
          </RouterLink>
          <RouterLink
            to="/resources"
            class="text-zinc-400 transition hover:text-zinc-100"
            exact-active-class="!text-teal-300"
          >
            Resources
          </RouterLink>
          <RouterLink
            to="/share"
            class="text-zinc-400 transition hover:text-zinc-100"
            exact-active-class="!text-teal-300"
          >
            Share
          </RouterLink>
          <RouterLink
            to="/notes"
            class="text-zinc-400 transition hover:text-zinc-100"
            exact-active-class="!text-teal-300"
          >
            Notes
          </RouterLink>
          <RouterLink
            to="/about"
            class="text-zinc-400 transition hover:text-zinc-100"
            exact-active-class="!text-teal-300"
          >
            About
          </RouterLink>
          <RouterLink
            to="/admin"
            class="text-zinc-400 transition hover:text-zinc-100"
            :class="{ '!text-teal-300': adminActive }"
          >
            Admin
          </RouterLink>
          <RouterLink
            v-if="!authStore.isLoggedIn"
            to="/login"
            class="text-zinc-400 transition hover:text-zinc-100"
            exact-active-class="!text-teal-300"
          >
            Login
          </RouterLink>
          <button
            v-else
            type="button"
            class="text-zinc-400 transition hover:text-zinc-100"
            @click="logout"
          >
            Logout ({{ authStore.username }})
          </button>
        </nav>
      </div>
    </header>
    <main>
      <RouterView />
    </main>
  </div>
</template>
