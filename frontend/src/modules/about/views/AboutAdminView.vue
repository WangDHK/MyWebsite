<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import axios from 'axios'
import { fetchAbout, updateAbout } from '@/modules/about/services/aboutService'
import type { AboutWritePayload } from '@/modules/about/types/about'

const loading = ref(false)
const saving = ref(false)
const error = ref<string | null>(null)
const formError = ref<string | null>(null)
const savedHint = ref(false)

const form = reactive({
  displayName: '',
  headline: '',
  bio: '',
  githubUrl: '',
  email: '',
  deskVisibility: 'PUBLIC' as 'PUBLIC' | 'PRIVATE',
  workStartDate: '',
})

function axiosMessage(e: unknown, fallback: string): string {
  if (axios.isAxiosError(e)) {
    const message = (e.response?.data as { message?: string } | undefined)?.message
    return message ?? e.message
  }
  return e instanceof Error ? e.message : fallback
}

async function loadAbout() {
  loading.value = true
  error.value = null
  try {
    const profile = await fetchAbout()
    form.displayName = profile.displayName
    form.headline = profile.headline ?? ''
    form.bio = profile.bio ?? ''
    form.githubUrl = profile.githubUrl ?? ''
    form.email = profile.email ?? ''
    form.deskVisibility = profile.deskVisibility ?? 'PUBLIC'
    form.workStartDate = profile.workStartDate ?? ''
  } catch (e) {
    error.value = axiosMessage(e, 'Failed to load about')
  } finally {
    loading.value = false
  }
}

function toPayload(): AboutWritePayload {
  return {
    displayName: form.displayName.trim(),
    headline: form.headline.trim() || null,
    bio: form.bio.trim() || null,
    githubUrl: form.githubUrl.trim() || null,
    email: form.email.trim() || null,
    deskVisibility: form.deskVisibility,
    workStartDate: form.workStartDate.trim() || null,
  }
}

async function submitForm() {
  formError.value = null
  savedHint.value = false
  if (!form.displayName.trim()) {
    formError.value = '显示名为必填项'
    return
  }

  saving.value = true
  try {
    await updateAbout(toPayload())
    savedHint.value = true
  } catch (e) {
    formError.value = axiosMessage(e, '保存失败')
  } finally {
    saving.value = false
  }
}

onMounted(() => {
  void loadAbout()
})
</script>

<template>
  <section class="mx-auto max-w-3xl px-4 py-12">
    <div class="mb-8 flex flex-wrap items-end justify-between gap-4">
      <div>
        <p class="mb-2 text-sm tracking-wide text-teal-300/80">About Admin</p>
        <h1 class="text-3xl font-semibold tracking-tight text-zinc-50">编辑关于我</h1>
        <p class="mt-2 max-w-xl text-sm text-zinc-400">
          单条资料记录。写接口需 JWT。
        </p>
      </div>
      <div class="flex flex-wrap gap-4 text-sm">
        <RouterLink to="/admin" class="text-teal-300 hover:underline">管理中心</RouterLink>
        <RouterLink to="/about" class="text-zinc-400 hover:underline">返回公开页</RouterLink>
      </div>
    </div>

    <div
      v-if="error"
      class="mb-6 rounded-lg border border-rose-500/30 bg-rose-500/10 px-4 py-3 text-rose-200"
    >
      {{ error }}
    </div>

    <div
      v-if="loading"
      class="rounded-lg border border-white/10 bg-white/5 px-4 py-6 text-zinc-300"
    >
      加载中…
    </div>

    <form
      v-else
      class="space-y-4 rounded-lg border border-white/10 bg-zinc-900/50 p-4"
      @submit.prevent="submitForm"
    >
      <label class="block text-sm text-zinc-300">
        显示名 *
        <input
          v-model="form.displayName"
          class="mt-1 w-full rounded-md border border-white/10 bg-zinc-950 px-3 py-2 text-zinc-100 outline-none focus:border-teal-400/50"
          required
        />
      </label>
      <label class="block text-sm text-zinc-300">
        一句话介绍
        <input
          v-model="form.headline"
          class="mt-1 w-full rounded-md border border-white/10 bg-zinc-950 px-3 py-2 text-zinc-100 outline-none focus:border-teal-400/50"
        />
      </label>
      <label class="block text-sm text-zinc-300">
        正文
        <textarea
          v-model="form.bio"
          rows="8"
          class="mt-1 w-full rounded-md border border-white/10 bg-zinc-950 px-3 py-2 text-zinc-100 outline-none focus:border-teal-400/50"
        />
      </label>
      <label class="block text-sm text-zinc-300">
        GitHub URL
        <input
          v-model="form.githubUrl"
          type="url"
          class="mt-1 w-full rounded-md border border-white/10 bg-zinc-950 px-3 py-2 text-zinc-100 outline-none focus:border-teal-400/50"
        />
      </label>
      <label class="block text-sm text-zinc-300">
        Email
        <input
          v-model="form.email"
          type="email"
          class="mt-1 w-full rounded-md border border-white/10 bg-zinc-950 px-3 py-2 text-zinc-100 outline-none focus:border-teal-400/50"
        />
      </label>
      <label class="block text-sm text-zinc-300">
        Desk 可见性
        <select
          v-model="form.deskVisibility"
          class="mt-1 w-full rounded-md border border-white/10 bg-zinc-950 px-3 py-2 text-zinc-100 outline-none focus:border-teal-400/50"
        >
          <option value="PUBLIC">公开（任何人可访问 /desk）</option>
          <option value="PRIVATE">仅自己（需登录）</option>
        </select>
      </label>
      <label class="block text-sm text-zinc-300">
        工作起始日（Work days）
        <input
          v-model="form.workStartDate"
          type="date"
          class="mt-1 w-full rounded-md border border-white/10 bg-zinc-950 px-3 py-2 text-zinc-100 outline-none focus:border-teal-400/50"
        />
      </label>

      <p v-if="formError" class="text-sm text-rose-300">{{ formError }}</p>
      <p v-if="savedHint" class="text-sm text-teal-300">已保存</p>

      <button
        type="submit"
        class="rounded-md bg-teal-400 px-4 py-2 text-sm font-medium text-zinc-950 disabled:opacity-60"
        :disabled="saving"
      >
        {{ saving ? '保存中…' : '保存资料' }}
      </button>
    </form>
  </section>
</template>
