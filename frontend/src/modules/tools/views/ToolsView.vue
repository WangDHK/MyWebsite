<script setup lang="ts">
import { toolsCatalog } from '@/modules/tools/config/toolsCatalog'
</script>

<template>
  <section class="page-shell">
    <div class="page-header">
      <div>
        <p class="page-kicker">Tools</p>
        <h1 class="page-title">小工具</h1>
        <p class="page-lead">纯前端工具，数据不上传服务器。后续可继续加条目。</p>
      </div>
    </div>

    <ul class="grid gap-3 sm:grid-cols-2">
      <li v-for="tool in toolsCatalog" :key="tool.id">
        <RouterLink :to="tool.to" class="surface-card surface-card-link">
          <h2 class="item-title">{{ tool.title }}</h2>
          <p class="item-summary">{{ tool.description }}</p>
        </RouterLink>
      </li>
    </ul>
  </section>
</template>
