<script setup lang="ts"></script>

<template>
  <div class="min-h-screen">
    <header class="border-b border-white/10 px-4 py-4">
      <div class="mx-auto flex max-w-3xl items-center justify-between">
        <span class="text-sm font-semibold tracking-wide text-zinc-100">Jasper Platform</span>
        <span class="text-xs text-zinc-500">P1 vertical slice</span>
      </div>
    </header>
    <main>
      <RouterView />
    </main>
  </div>
</template>
