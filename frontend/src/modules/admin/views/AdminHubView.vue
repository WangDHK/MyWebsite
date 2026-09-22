<script setup lang="ts">
const modules = [
  {
    title: 'Navigation',
    description: '分类与链接 CRUD、回收站恢复。',
    to: '/navigation/admin',
    publicTo: '/navigation',
  },
  {
    title: 'Projects',
    description: '个人项目增删改、软删除与恢复。',
    to: '/projects/admin',
    publicTo: '/projects',
  },
  {
    title: 'Resources',
    description: '技术资源管理与回收站。',
    to: '/resources/admin',
    publicTo: '/resources',
  },
  {
    title: 'Share',
    description: '对外分享链接管理与回收站。',
    to: '/share/admin',
    publicTo: '/share',
  },
  {
    title: 'Bookmarks',
    description: '个人书签增删改、软删除与恢复。',
    to: '/bookmarks/admin',
    publicTo: '/bookmarks',
  },
  {
    title: 'Notes',
    description: '文章/笔记 CRUD、Markdown 正文与回收站。',
    to: '/notes/admin',
    publicTo: '/notes',
  },
  {
    title: 'About',
    description: '关于我资料：显示名、简介、社交链接。',
    to: '/about/admin',
    publicTo: '/about',
  },
] as const
</script>

<template>
  <section class="mx-auto max-w-3xl px-4 py-12">
    <p class="mb-2 text-sm tracking-wide text-teal-300/80">Admin</p>
    <h1 class="mb-3 text-3xl font-semibold tracking-tight text-zinc-50">管理中心</h1>
    <p class="mb-10 max-w-xl text-zinc-400">
      统一入口进入各业务模块管理页。顶栏只保留一个 Admin，模块写接口仍由 JWT 保护。
    </p>

    <ul class="space-y-3">
      <li
        v-for="item in modules"
        :key="item.to"
        class="rounded-lg border border-white/10 bg-zinc-900/60 px-4 py-4"
      >
        <div class="flex flex-wrap items-start justify-between gap-3">
          <div class="min-w-0 flex-1">
            <h2 class="text-lg font-medium text-zinc-100">{{ item.title }}</h2>
            <p class="mt-1 text-sm text-zinc-400">{{ item.description }}</p>
          </div>
          <div class="flex shrink-0 flex-wrap gap-3 text-sm">
            <RouterLink :to="item.to" class="text-teal-300 hover:underline">
              进入管理
            </RouterLink>
            <RouterLink :to="item.publicTo" class="text-zinc-400 hover:text-zinc-200 hover:underline">
              公开页
            </RouterLink>
          </div>
        </div>
      </li>
    </ul>
  </section>
</template>
