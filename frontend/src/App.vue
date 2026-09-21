<script setup lang="ts">
import { RouterLink, RouterView } from 'vue-router'
import { useAuthStore } from '@/modules/auth/stores/auth'

const authStore = useAuthStore()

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
        <nav class="flex items-center gap-4 text-sm">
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
            to="/navigation/admin"
            class="text-zinc-400 transition hover:text-zinc-100"
            exact-active-class="!text-teal-300"
          >
            Nav Admin
          </RouterLink>
          <RouterLink
            to="/projects/admin"
            class="text-zinc-400 transition hover:text-zinc-100"
            exact-active-class="!text-teal-300"
          >
            Proj Admin
          </RouterLink>
          <RouterLink
            to="/resources/admin"
            class="text-zinc-400 transition hover:text-zinc-100"
            exact-active-class="!text-teal-300"
          >
            Res Admin
          </RouterLink>
          <RouterLink
            to="/share/admin"
            class="text-zinc-400 transition hover:text-zinc-100"
            exact-active-class="!text-teal-300"
          >
            Share Admin
          </RouterLink>
          <RouterLink
            to="/notes/admin"
            class="text-zinc-400 transition hover:text-zinc-100"
            exact-active-class="!text-teal-300"
          >
            Notes Admin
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
