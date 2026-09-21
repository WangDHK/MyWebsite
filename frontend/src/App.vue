<script setup lang="ts">
import { RouterLink, RouterView } from 'vue-router'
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
            to="/navigation/admin"
            class="text-zinc-400 transition hover:text-zinc-100"
            exact-active-class="!text-teal-300"
          >
            Admin
          </RouterLink>
        </nav>
      </div>
    </header>
    <main>
      <RouterView />
    </main>
  </div>
</template>
