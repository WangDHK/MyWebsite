<script setup lang="ts">
import { computed, ref } from 'vue'
import { useI18n } from 'vue-i18n'
import {
  dateToTimestamp,
  formatLocale,
  nowAs,
  parseLocalDateTimeInput,
  parseTimestampInput,
  timestampToDate,
  toDatetimeLocalValue,
  type TimestampUnit,
} from '@/modules/tools/utils/timestamp'

const { t } = useI18n()
const unit = ref<TimestampUnit>('seconds')
const stampInput = ref(String(nowAs('seconds')))
const dateInput = ref(toDatetimeLocalValue(new Date()))
const copyHint = ref<string | null>(null)

const parsedStamp = computed(() => parseTimestampInput(stampInput.value))
const fromStamp = computed(() => {
  if (parsedStamp.value == null) return null
  return timestampToDate(parsedStamp.value, unit.value)
})

const stampError = computed(() => {
  if (!stampInput.value.trim()) return null
  if (parsedStamp.value == null) return '请输入合法整数时间戳'
  if (!fromStamp.value) return '无法转换为日期'
  return null
})

function useNow() {
  stampInput.value = String(nowAs(unit.value))
  const date = timestampToDate(parsedStamp.value ?? nowAs(unit.value), unit.value)
  if (date) dateInput.value = toDatetimeLocalValue(date)
}

function stampToDate() {
  if (!fromStamp.value) return
  dateInput.value = toDatetimeLocalValue(fromStamp.value)
}

function dateToStamp() {
  const date = parseLocalDateTimeInput(dateInput.value)
  if (!date) return
  stampInput.value = String(dateToTimestamp(date, unit.value))
}

function onUnitChange() {
  const date = parseLocalDateTimeInput(dateInput.value) ?? fromStamp.value
  if (date) {
    stampInput.value = String(dateToTimestamp(date, unit.value))
    dateInput.value = toDatetimeLocalValue(date)
  } else {
    useNow()
  }
}

async function copyStamp() {
  try {
    await navigator.clipboard.writeText(stampInput.value.trim())
    copyHint.value = '已复制时间戳'
    window.setTimeout(() => {
      copyHint.value = null
    }, 1500)
  } catch {
    copyHint.value = '复制失败'
  }
}
</script>

<template>
  <section class="page-shell">
    <RouterLink to="/tools" class="page-back-link">{{ t('common.backToTools') }}</RouterLink>

    <p class="page-kicker">{{ t('pages.timestamp.kicker') }}</p>
    <h1 class="page-title">{{ t('pages.timestamp.title') }}</h1>
    <p class="page-lead mb-8">{{ t('pages.timestamp.lead') }}</p>

    <div class="space-y-6">
      <div class="surface-card space-y-4">
        <div class="flex flex-wrap items-center gap-4 text-sm">
          <span class="text-[var(--color-fg-muted)]">单位</span>
          <label class="inline-flex items-center gap-2 text-[var(--color-fg)]">
            <input v-model="unit" type="radio" value="seconds" @change="onUnitChange" />
            秒
          </label>
          <label class="inline-flex items-center gap-2 text-[var(--color-fg)]">
            <input v-model="unit" type="radio" value="milliseconds" @change="onUnitChange" />
            毫秒
          </label>
          <button
            type="button"
            class="rounded-[var(--radius-sm)] border border-[var(--color-border)] px-3 py-1 text-[var(--color-fg-muted)] hover:text-[var(--color-fg)]"
            @click="useNow"
          >
            填入当前时间
          </button>
        </div>

        <label class="field-label !mb-0">
          时间戳
          <input v-model="stampInput" class="field-input font-mono" inputmode="numeric" />
        </label>
        <p v-if="stampError" class="text-sm text-rose-300">{{ stampError }}</p>
        <p v-else-if="fromStamp" class="text-sm text-[var(--color-fg-muted)]">
          本地时间：{{ formatLocale(fromStamp) }} · ISO：{{ fromStamp.toISOString() }}
        </p>

        <div class="flex flex-wrap gap-3">
          <button
            type="button"
            class="rounded-[var(--radius-sm)] bg-[var(--color-accent)] px-4 py-2 text-sm font-medium text-[var(--color-bg-base)]"
            @click="stampToDate"
          >
            时间戳 → 日期
          </button>
          <button
            type="button"
            class="rounded-[var(--radius-sm)] border border-[var(--color-border)] px-4 py-2 text-sm text-[var(--color-fg)]"
            @click="copyStamp"
          >
            复制时间戳
          </button>
        </div>
        <p v-if="copyHint" class="text-sm text-[var(--color-accent)]">{{ copyHint }}</p>
      </div>

      <div class="surface-card space-y-4">
        <label class="field-label !mb-0">
          本地日期时间
          <input v-model="dateInput" type="datetime-local" step="1" class="field-input" />
        </label>
        <button
          type="button"
          class="rounded-[var(--radius-sm)] bg-[var(--color-accent)] px-4 py-2 text-sm font-medium text-[var(--color-bg-base)]"
          @click="dateToStamp"
        >
          日期 → 时间戳
        </button>
      </div>
    </div>
  </section>
</template>
