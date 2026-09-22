<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { fetchAbout } from '@/modules/about/services/aboutService'
import type { AboutProfile } from '@/modules/about/types/about'
import { fetchNotes } from '@/modules/notes/services/noteService'
import type { NoteItem } from '@/modules/notes/types/note'
import {
  buildMonthGrid,
  calcWorkDays,
  deskComingSoon,
  DESK_RECENT_NOTES_LIMIT,
  deskModuleShortcuts,
  formatMonthTitle,
} from '@/modules/desk/utils/deskMath'

const profile = ref<AboutProfile | null>(null)
const recentNotes = ref<NoteItem[]>([])
const notesError = ref<string | null>(null)
const loading = ref(true)
const error = ref<string | null>(null)

const cursor = ref(new Date())
const year = computed(() => cursor.value.getFullYear())
const monthIndex = computed(() => cursor.value.getMonth())
const monthTitle = computed(() => formatMonthTitle(year.value, monthIndex.value))
const cells = computed(() => buildMonthGrid(year.value, monthIndex.value))
const workDays = computed(() => calcWorkDays(profile.value?.workStartDate))

const weekdayLabels = ['日', '一', '二', '三', '四', '五', '六']

function prevMonth() {
  cursor.value = new Date(year.value, monthIndex.value - 1, 1)
}

function nextMonth() {
  cursor.value = new Date(year.value, monthIndex.value + 1, 1)
}

onMounted(async () => {
  loading.value = true
  error.value = null
  notesError.value = null

  const [aboutResult, notesResult] = await Promise.allSettled([fetchAbout(), fetchNotes()])

  if (aboutResult.status === 'fulfilled') {
    profile.value = aboutResult.value
  } else {
    error.value = '无法加载 Desk 资料'
    profile.value = null
  }

  if (notesResult.status === 'fulfilled') {
    recentNotes.value = notesResult.value.slice(0, DESK_RECENT_NOTES_LIMIT)
  } else {
    notesError.value = '最近笔记暂时不可用'
    recentNotes.value = []
  }

  loading.value = false
})
</script>

<template>
  <section class="px-4 py-10 sm:px-8 lg:px-12">
    <div class="mx-auto max-w-6xl">
      <p class="mb-2 text-xs font-medium tracking-[0.18em] text-[var(--color-accent)] uppercase">
        Desk
      </p>
      <h1 class="font-display text-3xl font-semibold tracking-tight text-[var(--color-fg)]">
        Personal desk
      </h1>
      <p class="mt-2 max-w-xl text-sm text-[var(--color-fg-muted)]">
        身份、工作天数、月历、最近笔记与模块捷径。未上线能力以占位保留栅格。
      </p>

      <div
        v-if="loading"
        class="mt-8 rounded-[var(--radius-md)] border border-[var(--color-border)] bg-[var(--color-bg-elevated)] px-4 py-8 text-[var(--color-fg-muted)]"
      >
        加载中…
      </div>
      <div
        v-else-if="error"
        class="mt-8 rounded-[var(--radius-md)] border border-rose-500/30 bg-rose-500/10 px-4 py-6 text-rose-200"
      >
        {{ error }}
      </div>

      <div v-else class="desk-grid mt-8 grid gap-4 lg:grid-cols-12">
        <!-- Identity -->
        <article
          class="rounded-[var(--radius-md)] border border-[var(--color-border)] bg-[var(--color-bg-elevated)] p-5 lg:col-span-6"
        >
          <p class="text-xs tracking-[0.14em] text-[var(--color-fg-muted)] uppercase">Identity</p>
          <h2 class="font-display mt-3 text-2xl font-semibold text-[var(--color-fg)]">
            {{ profile?.displayName || '—' }}
          </h2>
          <p class="mt-2 text-sm text-[var(--color-fg-muted)]">
            {{ profile?.headline || '暂无简介' }}
          </p>
          <RouterLink
            to="/about"
            class="mt-4 inline-block text-sm text-[var(--color-accent)] hover:underline"
          >
            查看 About
          </RouterLink>
        </article>

        <!-- Work days -->
        <article
          class="rounded-[var(--radius-md)] border border-[var(--color-border)] bg-[var(--color-bg-elevated)] p-5 lg:col-span-3"
        >
          <p class="text-xs tracking-[0.14em] text-[var(--color-fg-muted)] uppercase">Work days</p>
          <p class="font-display mt-3 text-4xl font-semibold text-[var(--color-accent)]">
            {{ workDays ?? '—' }}
          </p>
          <p class="mt-2 text-xs text-[var(--color-fg-muted)]">
            <template v-if="profile?.workStartDate">
              自 {{ profile.workStartDate }} 起（含今日）
            </template>
            <template v-else>未设置起始日</template>
          </p>
        </article>

        <!-- Calendar -->
        <article
          class="rounded-[var(--radius-md)] border border-[var(--color-border)] bg-[var(--color-bg-elevated)] p-5 lg:col-span-3"
        >
          <div class="mb-3 flex items-center justify-between gap-2">
            <p class="text-xs tracking-[0.14em] text-[var(--color-fg-muted)] uppercase">Calendar</p>
            <div class="flex gap-1">
              <button
                type="button"
                class="rounded-[var(--radius-sm)] border border-[var(--color-border)] px-2 py-0.5 text-xs text-[var(--color-fg-muted)] hover:text-[var(--color-fg)]"
                @click="prevMonth"
              >
                ‹
              </button>
              <button
                type="button"
                class="rounded-[var(--radius-sm)] border border-[var(--color-border)] px-2 py-0.5 text-xs text-[var(--color-fg-muted)] hover:text-[var(--color-fg)]"
                @click="nextMonth"
              >
                ›
              </button>
            </div>
          </div>
          <p class="mb-3 font-display text-sm font-medium text-[var(--color-fg)]">{{ monthTitle }}</p>
          <div class="grid grid-cols-7 gap-1 text-center text-[0.65rem] text-[var(--color-fg-muted)]">
            <span v-for="label in weekdayLabels" :key="label">{{ label }}</span>
          </div>
          <div class="mt-1 grid grid-cols-7 gap-1">
            <span
              v-for="(cell, idx) in cells"
              :key="idx"
              class="flex aspect-square items-center justify-center rounded text-[0.7rem]"
              :class="{
                'text-[var(--color-fg-muted)]/40': !cell.inMonth,
                'text-[var(--color-fg)]': cell.inMonth && !cell.isToday,
                'bg-[var(--color-accent-soft)] font-medium text-[var(--color-accent)]': cell.isToday,
              }"
            >
              {{ cell.date.getDate() }}
            </span>
          </div>
          <p class="mt-3 text-[0.7rem] text-[var(--color-fg-muted)]">暂无日程事件</p>
        </article>

        <!-- Recent notes -->
        <article
          class="rounded-[var(--radius-md)] border border-[var(--color-border)] bg-[var(--color-bg-elevated)] p-5 lg:col-span-7"
        >
          <div class="mb-4 flex flex-wrap items-center justify-between gap-2">
            <p class="text-xs tracking-[0.14em] text-[var(--color-fg-muted)] uppercase">
              Recent notes
            </p>
            <RouterLink
              to="/notes"
              class="text-xs text-[var(--color-accent)] hover:underline"
            >
              全部笔记
            </RouterLink>
          </div>

          <p v-if="notesError" class="text-sm text-[var(--color-fg-muted)]">{{ notesError }}</p>
          <ul v-else-if="recentNotes.length > 0" class="space-y-3">
            <li v-for="note in recentNotes" :key="note.id">
              <RouterLink
                :to="`/notes/${note.slug}`"
                class="block rounded-[var(--radius-sm)] border border-[var(--color-border)] px-3 py-3 transition hover:border-[var(--color-accent)]/40 hover:bg-[var(--color-bg-muted)]"
              >
                <div class="text-sm font-medium text-[var(--color-fg)]">{{ note.title }}</div>
                <p class="mt-1 line-clamp-2 text-xs text-[var(--color-fg-muted)]">
                  {{ note.summary || '暂无摘要' }}
                </p>
              </RouterLink>
            </li>
          </ul>
          <p v-else class="text-sm text-[var(--color-fg-muted)]">暂无笔记</p>
        </article>

        <!-- Coming soon -->
        <article
          class="rounded-[var(--radius-md)] border border-dashed border-[var(--color-border)] bg-[var(--color-bg-elevated)]/50 p-5 lg:col-span-5"
        >
          <p class="mb-4 text-xs tracking-[0.14em] text-[var(--color-fg-muted)] uppercase">
            Coming soon
          </p>
          <ul class="space-y-3">
            <li
              v-for="item in deskComingSoon"
              :key="item.title"
              class="rounded-[var(--radius-sm)] border border-dashed border-[var(--color-border)] px-3 py-3"
            >
              <div class="flex items-center justify-between gap-2">
                <div class="text-sm font-medium text-[var(--color-fg)]">{{ item.title }}</div>
                <span class="text-[0.65rem] tracking-wide text-[var(--color-fg-muted)] uppercase">
                  Soon
                </span>
              </div>
              <p class="mt-1 text-xs text-[var(--color-fg-muted)]">{{ item.description }}</p>
            </li>
          </ul>
        </article>

        <!-- Shortcuts -->
        <article
          class="rounded-[var(--radius-md)] border border-[var(--color-border)] bg-[var(--color-bg-elevated)] p-5 lg:col-span-12"
        >
          <p class="mb-4 text-xs tracking-[0.14em] text-[var(--color-fg-muted)] uppercase">
            Module shortcuts
          </p>
          <ul class="grid gap-3 sm:grid-cols-2 lg:grid-cols-3">
            <li v-for="item in deskModuleShortcuts" :key="item.to">
              <RouterLink
                :to="item.to"
                class="block rounded-[var(--radius-sm)] border border-[var(--color-border)] px-4 py-3 transition hover:border-[var(--color-accent)]/40 hover:bg-[var(--color-bg-muted)]"
              >
                <div class="text-sm font-medium text-[var(--color-fg)]">{{ item.title }}</div>
                <p class="mt-1 text-xs text-[var(--color-fg-muted)]">{{ item.description }}</p>
              </RouterLink>
            </li>
          </ul>
        </article>
      </div>
    </div>
  </section>
</template>
