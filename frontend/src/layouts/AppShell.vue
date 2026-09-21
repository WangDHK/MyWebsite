<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import AppTopbar from '@/components/app/AppTopbar.vue'
import AppSidebar from '@/components/app/AppSidebar.vue'

const route = useRoute()
const sidebarOpen = ref(false)

const showSidebar = computed(() => route.meta.hideSidebar !== true)

watch(
  () => route.fullPath,
  () => {
    sidebarOpen.value = false
  },
)

function toggleSidebar() {
  sidebarOpen.value = !sidebarOpen.value
}

function closeSidebar() {
  sidebarOpen.value = false
}
</script>

<template>
  <div class="app-atmosphere min-h-screen">
    <AppTopbar :sidebar-open="sidebarOpen" @toggle-sidebar="toggleSidebar" />

    <div class="relative">
      <AppSidebar v-if="showSidebar" :open="sidebarOpen" @navigate="closeSidebar" />

      <main
        class="shell-main-enter min-h-[calc(100vh-var(--shell-topbar-h))]"
        :class="showSidebar ? 'lg:pl-[var(--shell-sidebar-w)]' : ''"
      >
        <slot />
      </main>
    </div>
  </div>
</template>
