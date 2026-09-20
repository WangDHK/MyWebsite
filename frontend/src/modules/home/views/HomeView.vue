<script setup lang="ts">
import { onMounted } from 'vue'
import { storeToRefs } from 'pinia'
import { useDemoItemStore } from '@/stores/demoItem'

const demoItemStore = useDemoItemStore()
const { items, loading, error } = storeToRefs(demoItemStore)

onMounted(() => {
  void demoItemStore.loadItems()
})
</script>

<template>
  <section class="mx-auto max-w-3xl px-4 py-16">
    <p class="mb-2 text-sm tracking-wide text-teal-300/80">Platform smoke test</p>
    <h1 class="mb-3 text-4xl font-semibold tracking-tight text-zinc-50">Jasper Platform</h1>
    <p class="mb-10 max-w-xl text-zinc-400">
      Minimal vertical slice: Vue → Axios → Spring Boot → JPA → MySQL → JSON → UI.
    </p>

    <div
      v-if="loading"
      class="rounded-lg border border-white/10 bg-white/5 px-4 py-6 text-zinc-300"
    >
      Loading demo items…
    </div>

    <div
      v-else-if="error"
      class="rounded-lg border border-rose-500/30 bg-rose-500/10 px-4 py-6 text-rose-200"
    >
      {{ error }}
    </div>

    <ul v-else class="space-y-3">
      <li
        v-for="item in items"
        :key="item.id"
        class="rounded-lg border border-white/10 bg-zinc-900/60 px-4 py-4"
      >
        <div class="flex items-start justify-between gap-4">
          <div>
            <h2 class="text-lg font-medium text-zinc-100">{{ item.name }}</h2>
            <p class="mt-1 text-sm text-zinc-400">
              {{ item.description || 'No description' }}
            </p>
          </div>
          <span
            class="shrink-0 rounded-md border border-teal-400/30 bg-teal-400/10 px-2 py-1 text-xs text-teal-200"
          >
            {{ item.status }}
          </span>
        </div>
      </li>

      <li
        v-if="items.length === 0"
        class="rounded-lg border border-dashed border-white/15 px-4 py-8 text-center text-zinc-500"
      >
        No items returned from API.
      </li>
    </ul>
  </section>
</template>
