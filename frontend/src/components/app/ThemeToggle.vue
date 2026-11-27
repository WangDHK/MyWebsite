<script setup lang="ts">
import { useTheme } from '@/composables/useTheme'

withDefaults(
  defineProps<{
    /** Extra classes for the button shell */
    buttonClass?: string
  }>(),
  {
    buttonClass: '',
  },
)

const { isDark, toggleTheme } = useTheme()
</script>

<template>
  <button
    type="button"
    :class="buttonClass"
    :aria-label="isDark ? '切换到浅色主题' : '切换到深色主题'"
    @click="toggleTheme"
  >
    <!-- Sun when dark (click → light); moon when light (click → dark) -->
    <svg
      v-if="isDark"
      viewBox="0 0 24 24"
      width="18"
      height="18"
      fill="none"
      stroke="currentColor"
      stroke-width="1.8"
      aria-hidden="true"
    >
      <path
        d="M12 3v2M12 19v2M4.9 4.9l1.4 1.4M17.7 17.7l1.4 1.4M3 12h2M19 12h2M4.9 19.1l1.4-1.4M17.7 6.3l1.4-1.4"
        stroke-linecap="round"
      />
      <circle cx="12" cy="12" r="4" />
    </svg>
    <svg
      v-else
      viewBox="0 0 24 24"
      width="18"
      height="18"
      fill="none"
      stroke="currentColor"
      stroke-width="1.8"
      aria-hidden="true"
    >
      <path
        d="M21 14.5A8.5 8.5 0 0 1 9.5 3 7 7 0 1 0 21 14.5z"
        stroke-linecap="round"
        stroke-linejoin="round"
      />
    </svg>
  </button>
</template>
