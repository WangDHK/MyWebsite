<script setup lang="ts">
import { ref } from 'vue'
import { useI18n } from 'vue-i18n'
import { formatJson } from '@/modules/tools/utils/jsonFormat'

const { t } = useI18n()

const input = ref('{\n  "hello": "jasper"\n}')
const output = ref('')
const error = ref<string | null>(null)
const copyHint = ref<string | null>(null)

function runFormat(pretty: boolean) {
  const result = formatJson(input.value, pretty)
  if (result.ok) {
    error.value = null
    output.value = result.text
    input.value = result.text
  } else {
    error.value = result.message
    output.value = ''
  }
}

async function copyOutput() {
  if (!output.value) return
  try {
    await navigator.clipboard.writeText(output.value)
    copyHint.value = '已复制结果'
    window.setTimeout(() => {
      copyHint.value = null
    }, 1500)
  } catch {
    copyHint.value = '复制失败'
  }
}
</script>

<template>
  <section class="page-shell page-shell-wide">
    <RouterLink to="/tools" class="page-back-link">{{ t('common.backToTools') }}</RouterLink>

    <p class="page-kicker">{{ t('pages.json.kicker') }}</p>
    <h1 class="page-title">{{ t('pages.json.title') }}</h1>
    <p class="page-lead mb-8">{{ t('pages.json.lead') }}</p>

    <div class="space-y-4">
      <label class="field-label !mb-0">
        输入
        <textarea
          v-model="input"
          rows="12"
          class="field-input font-mono text-sm"
          spellcheck="false"
        />
      </label>

      <div class="flex flex-wrap gap-3">
        <button
          type="button"
          class="rounded-[var(--radius-sm)] bg-[var(--color-accent)] px-4 py-2 text-sm font-medium text-[var(--color-bg-base)]"
          @click="runFormat(true)"
        >
          格式化
        </button>
        <button
          type="button"
          class="rounded-[var(--radius-sm)] border border-[var(--color-border)] px-4 py-2 text-sm text-[var(--color-fg)]"
          @click="runFormat(false)"
        >
          压缩
        </button>
        <button
          type="button"
          class="rounded-[var(--radius-sm)] border border-[var(--color-border)] px-4 py-2 text-sm text-[var(--color-fg)]"
          :disabled="!output"
          @click="copyOutput"
        >
          复制结果
        </button>
      </div>

      <p v-if="error" class="text-sm text-rose-300">{{ error }}</p>
      <p v-else-if="copyHint" class="text-sm text-[var(--color-accent)]">{{ copyHint }}</p>

      <label v-if="output" class="field-label !mb-0">
        结果预览
        <textarea
          :value="output"
          rows="12"
          readonly
          class="field-input font-mono text-sm"
        />
      </label>
    </div>
  </section>
</template>
