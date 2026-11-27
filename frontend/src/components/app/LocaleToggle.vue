<script setup lang="ts">
import { computed } from 'vue'
import { useI18n } from 'vue-i18n'
import { setAppLocale, type AppLocale } from '@/i18n'

defineProps<{
  /** Reserved for denser placements; styling is already compact. */
  compact?: boolean
}>()

const { t, locale } = useI18n()

const current = computed(() => (locale.value === 'en' ? 'en' : 'zh-CN') as AppLocale)

function select(next: AppLocale) {
  if (next === current.value) return
  setAppLocale(next)
}
</script>

<template>
  <div
    class="locale-toggle inline-flex items-center rounded-[var(--radius-sm)] border border-[var(--color-border)] bg-[var(--glass-panel-bg)] p-0.5"
    role="group"
    :aria-label="t('shell.language')"
  >
    <button
      type="button"
      class="locale-toggle__btn"
      :class="{ 'is-active': current === 'zh-CN' }"
      :aria-pressed="current === 'zh-CN'"
      @click="select('zh-CN')"
    >
      {{ t('shell.langZh') }}
    </button>
    <button
      type="button"
      class="locale-toggle__btn"
      :class="{ 'is-active': current === 'en' }"
      :aria-pressed="current === 'en'"
      @click="select('en')"
    >
      {{ t('shell.langEn') }}
    </button>
  </div>
</template>

<style scoped>
.locale-toggle__btn {
  border: 0;
  background: transparent;
  color: var(--color-fg-muted);
  cursor: pointer;
  font-size: 0.72rem;
  font-weight: 600;
  letter-spacing: 0.02em;
  line-height: 1;
  min-height: 1.85rem;
  padding: 0 0.55rem;
  border-radius: calc(var(--radius-sm) - 2px);
  transition:
    color 0.15s ease,
    background 0.15s ease;
}

.locale-toggle__btn:hover {
  color: var(--color-fg);
}

.locale-toggle__btn.is-active {
  background: color-mix(in srgb, var(--color-accent) 18%, transparent);
  color: var(--color-accent);
}
</style>
