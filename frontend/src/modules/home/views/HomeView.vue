<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { fetchAbout } from '@/modules/about/services/aboutService'
import type { AboutProfile } from '@/modules/about/types/about'

const profile = ref<AboutProfile | null>(null)

const modules = [
  {
    title: 'Navigation',
    description: '分类导航与常用链接。',
    to: '/navigation',
  },
  {
    title: 'Projects',
    description: '个人项目与作品展示。',
    to: '/projects',
  },
  {
    title: 'Resources',
    description: '技术资源与学习资料。',
    to: '/resources',
  },
  {
    title: 'Share',
    description: '对外推荐的分享条目。',
    to: '/share',
  },
  {
    title: 'Notes',
    description: '文章与笔记（Markdown）。',
    to: '/notes',
  },
  {
    title: 'About',
    description: '关于我与联系方式。',
    to: '/about',
  },
] as const

onMounted(async () => {
  try {
    profile.value = await fetchAbout()
  } catch {
    profile.value = null
  }
})
</script>

<template>
  <section class="mx-auto max-w-3xl px-4 py-16">
    <p class="mb-2 text-sm tracking-wide text-teal-300/80">Jasper Platform</p>
    <h1 class="mb-3 text-4xl font-semibold tracking-tight text-zinc-50">
      {{ profile?.displayName || 'Jasper Platform' }}
    </h1>
    <p class="mb-4 max-w-xl text-lg text-zinc-300">
      {{ profile?.headline || 'Personal web platform built for long-term maintenance.' }}
    </p>
    <p class="mb-10 max-w-xl text-zinc-400">
      Vue 3 + Spring Boot + MySQL。从导航、项目到笔记，按模块持续扩展。
    </p>

    <div class="mb-10 flex flex-wrap gap-3 text-sm">
      <RouterLink
        to="/navigation"
        class="rounded-md bg-teal-400 px-4 py-2 font-medium text-zinc-950 transition hover:bg-teal-300"
      >
        浏览导航
      </RouterLink>
      <RouterLink
        to="/about"
        class="rounded-md border border-white/15 px-4 py-2 text-zinc-200 transition hover:border-white/30"
      >
        关于我
      </RouterLink>
    </div>

    <h2 class="mb-4 text-sm font-medium tracking-wide text-zinc-400">模块入口</h2>
    <ul class="grid gap-3 sm:grid-cols-2">
      <li v-for="item in modules" :key="item.to">
        <RouterLink
          :to="item.to"
          class="block rounded-lg border border-white/10 bg-zinc-900/60 px-4 py-4 transition hover:border-teal-400/40 hover:bg-zinc-900"
        >
          <div class="text-base font-medium text-zinc-100">{{ item.title }}</div>
          <p class="mt-1 text-sm text-zinc-400">{{ item.description }}</p>
        </RouterLink>
      </li>
    </ul>
  </section>
</template>
