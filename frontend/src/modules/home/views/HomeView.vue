<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { fetchAbout } from '@/modules/about/services/aboutService'
import type { AboutProfile } from '@/modules/about/types/about'
import { landingFeaturedLinks } from '@/config/nav'

const profile = ref<AboutProfile | null>(null)

const bioPreview = computed(() => {
  const bio = profile.value?.bio?.trim()
  if (!bio) return null
  const oneLine = bio.replace(/\s+/g, ' ')
  return oneLine.length > 180 ? `${oneLine.slice(0, 180)}…` : oneLine
})

onMounted(async () => {
  try {
    profile.value = await fetchAbout()
  } catch {
    profile.value = null
  }
})
</script>

<template>
  <section class="relative px-4 py-16 sm:px-8 lg:px-12 lg:py-24">
    <div class="mx-auto max-w-4xl">
      <p
        class="mb-4 text-xs font-medium tracking-[0.18em] text-[var(--color-accent)] uppercase"
      >
        Jasper Platform
      </p>
      <h1
        class="font-display max-w-3xl text-4xl leading-[1.1] font-semibold tracking-tight text-[var(--color-fg)] sm:text-5xl lg:text-6xl"
      >
        {{ profile?.displayName || 'Jasper Platform' }}
      </h1>
      <p class="mt-5 max-w-2xl text-lg text-[var(--color-fg-muted)] sm:text-xl">
        {{ profile?.headline || 'Personal web platform built for long-term maintenance.' }}
      </p>

      <div class="mt-10 flex flex-wrap gap-3 text-sm">
        <RouterLink
          to="/desk"
          class="rounded-[var(--radius-sm)] bg-[var(--color-accent)] px-5 py-2.5 font-medium text-[var(--color-bg-base)] transition hover:brightness-110"
        >
          进入 Desk
        </RouterLink>
        <RouterLink
          to="/about"
          class="rounded-[var(--radius-sm)] border border-[var(--color-border)] px-5 py-2.5 text-[var(--color-fg)] transition hover:border-[var(--color-accent)]/40"
        >
          关于我
        </RouterLink>
      </div>

      <p v-if="bioPreview" class="mt-12 max-w-2xl text-sm leading-relaxed text-[var(--color-fg-muted)]">
        {{ bioPreview }}
      </p>

      <div class="mt-14 border-t border-[var(--color-border)] pt-8">
        <p class="mb-3 text-xs tracking-[0.14em] text-[var(--color-fg-muted)] uppercase">
          精选入口
        </p>
        <ul class="flex flex-wrap gap-x-6 gap-y-2 text-sm">
          <li v-for="link in landingFeaturedLinks" :key="link.to">
            <RouterLink
              :to="link.to"
              class="text-[var(--color-fg-muted)] underline-offset-4 transition hover:text-[var(--color-accent)] hover:underline"
            >
              {{ link.label }}
            </RouterLink>
          </li>
        </ul>
      </div>
    </div>
  </section>
</template>
