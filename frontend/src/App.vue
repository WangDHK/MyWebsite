<script setup lang="ts">
import { computed } from 'vue'
import { RouterView, useRoute } from 'vue-router'
import AppShell from '@/layouts/AppShell.vue'

const route = useRoute()
const isBare = computed(() => route.meta.bare === true)
</script>

<template>
  <RouterView v-if="isBare" />
  <AppShell v-else>
    <RouterView />
  </AppShell>
</template>
