import { defineStore } from 'pinia'
import { ref } from 'vue'
import { fetchDemoItems } from '@/services/demoItemService'
import type { DemoItem } from '@/types/demoItem'

export const useDemoItemStore = defineStore('demoItem', () => {
  const items = ref<DemoItem[]>([])
  const loading = ref(false)
  const error = ref<string | null>(null)

  async function loadItems() {
    loading.value = true
    error.value = null
    try {
      items.value = await fetchDemoItems()
    } catch (e) {
      error.value = e instanceof Error ? e.message : 'Failed to load demo items'
      items.value = []
    } finally {
      loading.value = false
    }
  }

  return {
    items,
    loading,
    error,
    loadItems,
  }
})
