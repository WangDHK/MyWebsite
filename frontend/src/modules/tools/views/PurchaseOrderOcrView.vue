<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import type { ProductRecord, PurchaseImage } from '@/modules/tools/types/purchaseOrder'
import {
  createPurchaseOcrJob,
  deletePurchaseOcrJob,
  fetchPurchaseOcrJob,
  fetchPurchaseOcrStatus,
  type OcrJobStatus,
} from '@/modules/tools/services/purchaseOrderOcr'
import {
  appendImageFiles,
  isPurchaseImageReady,
  recreatePreviewUrl,
  removePurchaseImage,
  resolvePurchaseImageFile,
  revokeAllPreviewUrls,
} from '@/modules/tools/utils/purchaseOrderImage'
import {
  emptyPackageLine,
  mapOcrProductsToRecords,
  syncProductsAfterImageChange,
} from '@/modules/tools/utils/purchaseOrderMap'
import {
  clearPurchaseOcrSession,
  deleteImageBlob,
  formatSessionRestoredAt,
  hydratePurchaseImages,
  loadPurchaseOcrSession,
  persistImageBlobs,
  savePurchaseOcrSession,
} from '@/modules/tools/utils/purchaseOrderSession'
import { formatWeChatText } from '@/modules/tools/utils/purchaseOrderText'
import { checkProductWeight } from '@/modules/tools/utils/purchaseOrderWeight'

const { t, locale } = useI18n()
const fileInput = ref<HTMLInputElement | null>(null)
const images = ref<PurchaseImage[]>([])
const products = ref<ProductRecord[]>([])
const recognizing = ref(false)
const recognizeHint = ref<string | null>(null)
const uploadHint = ref<string | null>(null)
const copyHint = ref<string | null>(null)
const ocrConfigHint = ref<string | null>(null)
const sessionHint = ref<string | null>(null)
const previewImageId = ref<string | null>(null)
const dragOver = ref(false)
/** Skip IDB writes while hydrating / clearing. */
const sessionReady = ref(false)
const activeJobId = ref<string | null>(null)
let saveTimer: ReturnType<typeof setTimeout> | undefined
let pollTimer: ReturnType<typeof setTimeout> | undefined

const hasSessionWork = computed(
  () => images.value.length > 0 || products.value.length > 0,
)

/** Only images that still have local bytes and need OCR. */
const pendingImages = computed(() =>
  images.value.filter(
    (i) =>
      (i.status === 'queued' || i.status === 'failed') &&
      isPurchaseImageReady(i) &&
      !i.cacheMissing,
  ),
)

const missingCacheCount = computed(
  () => images.value.filter((i) => i.cacheMissing || !isPurchaseImageReady(i)).length,
)

const recognizeButtonLabel = computed(() => {
  if (recognizing.value) return '识别中…'
  const pending = pendingImages.value.length
  const hasDone = images.value.some((i) => i.status === 'done')
  if (pending > 0 && hasDone) return `继续识别（${pending}）`
  if (pending === 0 && (hasDone || products.value.length > 0)) return '重新识别全部'
  return '开始识别'
})

const wechatText = computed(() => formatWeChatText(products.value))
const previewImage = computed(
  () => images.value.find((i) => i.id === previewImageId.value) ?? null,
)

const weightByProductId = computed(() => {
  const map: Record<string, ReturnType<typeof checkProductWeight>> = {}
  for (const p of products.value) {
    map[p.id] = checkProductWeight(p)
  }
  return map
})

const statusLabel: Record<string, string> = {
  queued: '待识别',
  recognizing: '识别中',
  done: '已完成',
  failed: '失败',
  success: '识别成功',
  uncertain: '待确认',
  confirmed: '已确认',
}

function openFilePicker() {
  fileInput.value?.click()
}

async function applyAppend(files: FileList | File[]) {
  const beforeIds = new Set(images.value.map((i) => i.id))
  const result = appendImageFiles(images.value, files)
  images.value = result.images
  if (result.added === 0 && result.skipped > 0) {
    uploadHint.value = `未添加：有 ${result.skipped} 个文件不是支持的图片格式`
  } else if (result.skipped > 0) {
    uploadHint.value = `已追加 ${result.added} 张；跳过 ${result.skipped} 个非图片文件`
  } else if (result.added > 0) {
    uploadHint.value = `已追加 ${result.added} 张，当前共 ${images.value.length} 张（顺序=选择/拖入顺序）`
  } else {
    uploadHint.value = null
  }

  // Write new image bytes to IndexedDB immediately so refresh mid-OCR keeps them.
  const added = images.value.filter((img) => !beforeIds.has(img.id))
  if (added.length) {
    const saved = await persistImageBlobs(added)
    if (saved < added.length) {
      uploadHint.value = `已追加 ${result.added} 张，但有 ${added.length - saved} 张本地缓存写入失败（刷新后可能丢失预览）`
    }
  }
  await persistSession()
}

async function onFilesSelected(event: Event) {
  const input = event.target as HTMLInputElement
  if (!input.files?.length) return
  await applyAppend(input.files)
  input.value = ''
}

async function onDrop(event: DragEvent) {
  dragOver.value = false
  const files = event.dataTransfer?.files
  if (!files?.length) return
  await applyAppend(files)
}

async function removeImage(id: string) {
  images.value = removePurchaseImage(images.value, id)
  products.value = syncProductsAfterImageChange(products.value, images.value)
  if (previewImageId.value === id) previewImageId.value = null
  uploadHint.value = `已删除图片；剩余 ${images.value.length} 张（序号已重排）`
  // Await both so refresh cannot resurrect the deleted id from a stale store.
  await deleteImageBlob(id)
  await persistSession()
}

function openPreview(img: PurchaseImage) {
  if (!img.previewUrl) {
    recreatePreviewUrl(img)
  }
  if (!img.previewUrl) {
    uploadHint.value = '该图本地缓存缺失，无法预览；请重新添加图片'
    return
  }
  previewImageId.value = img.id
}

function closePreview() {
  previewImageId.value = null
}

function onThumbError(img: PurchaseImage) {
  if (!recreatePreviewUrl(img)) {
    img.cacheMissing = true
    img.previewUrl = ''
  }
}

function onPreviewKeydown(event: KeyboardEvent) {
  if (event.key === 'Escape' && previewImageId.value) {
    closePreview()
  }
}

let persistChain: Promise<void> = Promise.resolve()

function scheduleSessionSave() {
  if (!sessionReady.value) return
  if (saveTimer) clearTimeout(saveTimer)
  saveTimer = setTimeout(() => {
    void persistSession()
  }, 200)
}

/** Always queue saves so refresh cannot skip the last write. */
async function persistSession() {
  if (!sessionReady.value) return
  persistChain = persistChain
    .catch(() => undefined)
    .then(async () => {
      if (!images.value.length && !products.value.length) {
        await clearPurchaseOcrSession()
        return
      }
      await savePurchaseOcrSession({
        products: products.value,
        images: images.value,
        recognizeHint: recognizeHint.value,
        activeJobId: activeJobId.value,
      })
    })
  await persistChain
}

function stopPolling() {
  if (pollTimer) {
    clearTimeout(pollTimer)
    pollTimer = undefined
  }
}

function applyJobStatus(job: OcrJobStatus) {
  // Match by client image id (sent when creating the job), not by batch order index.
  const byId = new Map(job.images.map((img) => [img.imageId, img]))
  const finishedIds = new Set<string>()
  const fromServer: ProductRecord[] = []

  for (const image of images.value) {
    const remote = byId.get(image.id)
    if (!remote) continue

    if (remote.status === 'running') {
      image.status = 'recognizing'
      image.errorMessage = undefined
      continue
    }
    if (remote.status === 'queued') {
      image.status = 'queued'
      image.errorMessage = undefined
      continue
    }

    finishedIds.add(image.id)
    image.warnings = remote.warnings?.filter(Boolean) ?? []
    image.rawOcrText = remote.rawText ?? undefined

    if (remote.status === 'done') {
      image.status = 'done'
      image.errorMessage = undefined
      fromServer.push(...mapOcrProductsToRecords(image, remote.products))
    } else {
      image.status = 'failed'
      image.errorMessage = remote.errorMessage || '识别失败'
      if (remote.products?.length) {
        fromServer.push(...mapOcrProductsToRecords(image, remote.products))
      }
    }
  }

  // Keep products for images not in this job (already done earlier).
  const keptLocal = products.value.filter((p) => !finishedIds.has(p.sourceImageId))
  products.value = syncProductsAfterImageChange([...keptLocal, ...fromServer], images.value)

  if (job.status === 'running' || job.status === 'queued') {
    recognizing.value = true
    recognizeHint.value =
      job.currentIndex > 0
        ? `服务端识别本批第 ${job.currentIndex}/${job.total} 张（本批完成 ${job.completed}，失败 ${job.failed}）…刷新不会中断`
        : `服务端排队中，本批 ${job.total} 张…刷新不会中断`
  } else {
    recognizing.value = false
    recognizeHint.value = `本批识别结束：成功 ${job.completed} 张，失败 ${job.failed} 张；当前商品共 ${products.value.length} 条`
    activeJobId.value = null
  }
}

async function pollActiveJobOnce(): Promise<boolean> {
  const jobId = activeJobId.value
  if (!jobId) return false
  try {
    const job = await fetchPurchaseOcrJob(jobId)
    applyJobStatus(job)
    await persistSession()
    if (job.status === 'completed' || job.status === 'failed') {
      recognizing.value = false
      stopPolling()
      return false
    }
    return true
  } catch (err: unknown) {
    const msg = extractErrorMessage(err)
    // Job expired / missing — stop polling but keep local products.
    if (msg.includes('不存在') || msg.includes('404') || msg.includes('过期')) {
      recognizeHint.value = `服务端任务已结束或过期：${msg}`
      activeJobId.value = null
      recognizing.value = false
      stopPolling()
      await persistSession()
      return false
    }
    recognizeHint.value = `同步任务进度失败：${msg}（将重试）`
    return true
  }
}

function startPolling() {
  stopPolling()
  const tick = async () => {
    const cont = await pollActiveJobOnce()
    if (cont) {
      pollTimer = setTimeout(() => {
        void tick()
      }, 2000)
    }
  }
  void tick()
}

async function restartSession() {
  if (!hasSessionWork.value && !activeJobId.value) return
  const ok = window.confirm(
    '确定重新开始？将清空本页全部图片、识别结果与微信文本，并取消服务端未完成的识别任务。',
  )
  if (!ok) return

  stopPolling()
  const jobId = activeJobId.value
  sessionReady.value = false
  if (saveTimer) clearTimeout(saveTimer)
  revokeAllPreviewUrls(images.value)
  images.value = []
  products.value = []
  previewImageId.value = null
  recognizeHint.value = null
  uploadHint.value = null
  sessionHint.value = null
  activeJobId.value = null
  recognizing.value = false
  await clearPurchaseOcrSession()
  if (jobId) {
    try {
      await deletePurchaseOcrJob(jobId)
    } catch {
      // job may already be gone
    }
  }
  sessionReady.value = true
}

function flushSessionForUnload() {
  if (!sessionReady.value) return
  if (saveTimer) {
    clearTimeout(saveTimer)
    saveTimer = undefined
  }
  // localStorage meta write is sync inside save; blobs should already be in IDB
  // from persistImageBlobs / prior saves. Still kick a final save.
  void persistSession()
}

async function startRecognize() {
  if (!images.value.length) {
    recognizeHint.value = '请先上传图片'
    return
  }
  if (activeJobId.value && recognizing.value) {
    recognizeHint.value = '已有服务端识别任务进行中，请等待完成或点「重新开始」'
    return
  }

  const pending = pendingImages.value.slice().sort((a, b) => a.index - b.index)
  const hasDone = images.value.some((i) => i.status === 'done')
  const missing = missingCacheCount.value

  let targets = pending
  let incremental = pending.length > 0 && hasDone

  if (pending.length === 0) {
    if (missing > 0 && !images.value.some((i) => isPurchaseImageReady(i))) {
      recognizeHint.value = `有 ${missing} 张图本地缓存缺失且没有可上传的图片。请重新添加图片后再识别（已完成的商品结果仍保留）。`
      return
    }
    const readyAll = images.value
      .filter((i) => isPurchaseImageReady(i))
      .slice()
      .sort((a, b) => a.index - b.index)
    if (readyAll.length === 0) {
      recognizeHint.value = '没有可上传的图片文件，请重新添加后再识别'
      return
    }
    const ok = window.confirm(
      missing > 0
        ? `有 ${missing} 张图缓存缺失将被跳过。是否对其余 ${readyAll.length} 张全部重新识别并覆盖已有商品结果？`
        : '当前图片都已识别过。是否全部重新识别并覆盖已有商品结果？若只想识别新图，请先添加图片后再点「继续识别」。',
    )
    if (!ok) return
    targets = readyAll
    incremental = false
  }

  // Ensure we upload real bytes from the file store.
  const uploadItems = targets
    .map((img) => {
      const file = resolvePurchaseImageFile(img)
      return file ? { img, file } : null
    })
    .filter((x): x is { img: PurchaseImage; file: File } => x != null)

  if (!uploadItems.length) {
    recognizeHint.value =
      missing > 0
        ? `本地图片缓存缺失（${missing} 张），无法上传。请重新添加这些图片后再识别。`
        : '没有可上传的图片文件'
    return
  }

  stopPolling()
  recognizing.value = true

  if (!incremental) {
    products.value = []
    for (const { img } of uploadItems) {
      img.status = 'queued'
      img.errorMessage = undefined
      img.warnings = undefined
      img.rawOcrText = undefined
    }
  } else {
    for (const { img } of uploadItems) {
      img.status = 'queued'
      img.errorMessage = undefined
      img.warnings = undefined
      img.rawOcrText = undefined
    }
    // Drop stale products only for images we are about to re-run (e.g. failed → retry).
    const targetIds = new Set(uploadItems.map((x) => x.img.id))
    products.value = products.value.filter((p) => !targetIds.has(p.sourceImageId))
  }

  recognizeHint.value = incremental
    ? `增量识别：上传 ${uploadItems.length} 张未识别图片（已完成的结果会保留）…`
    : `正在上传 ${uploadItems.length} 张图片到服务端任务队列…`
  await persistSession()

  try {
    const { jobId } = await createPurchaseOcrJob(
      uploadItems.map(({ img, file }) => ({ file, clientImageId: img.id })),
    )
    activeJobId.value = jobId
    sessionHint.value = incremental
      ? `增量任务已创建（${jobId.slice(0, 8)}…）。仅识别新图，刷新可续接。`
      : `服务端任务已创建（${jobId.slice(0, 8)}…）。刷新页面会自动续接进度。`
    await persistSession()
    startPolling()
  } catch (err: unknown) {
    recognizing.value = false
    activeJobId.value = null
    recognizeHint.value = `创建识别任务失败：${extractErrorMessage(err)}`
    await persistSession()
  }
}

function extractErrorMessage(err: unknown): string {
  if (err && typeof err === 'object' && 'response' in err) {
    const data = (err as { response?: { data?: { message?: string } } }).response?.data
    if (data?.message) return data.message
  }
  if (err instanceof Error) return err.message
  return '识别失败'
}

function markConfirmed(product: ProductRecord) {
  product.status = 'confirmed'
}

/** All-digit codes starting with 1 are often OCR misreads of "j" + digits. */
function looksLikeJMisreadAsOne(code: string | null | undefined): boolean {
  return /^1\d{6,}$/.test((code ?? '').trim())
}

function fixLeadingOneToJ(product: ProductRecord) {
  const code = product.productCode.trim()
  if (!looksLikeJMisreadAsOne(code)) return
  product.productCode = `j${code.slice(1)}`
  if (product.status === 'uncertain' || product.status === 'failed') {
    product.status = 'confirmed'
  }
}

function addPackage(product: ProductRecord) {
  product.packages.push(emptyPackageLine())
}

function removePackage(product: ProductRecord, packageId: string) {
  if (product.packages.length <= 1) {
    product.packages = [emptyPackageLine()]
    return
  }
  product.packages = product.packages.filter((p) => p.id !== packageId)
}

function movePackage(product: ProductRecord, packageId: string, dir: -1 | 1) {
  const idx = product.packages.findIndex((p) => p.id === packageId)
  if (idx < 0) return
  const next = idx + dir
  if (next < 0 || next >= product.packages.length) return
  const copy = [...product.packages]
  const tmp = copy[idx]!
  copy[idx] = copy[next]!
  copy[next] = tmp
  product.packages = copy
}

function parseNullableNumber(raw: string): number | null {
  const t = raw.trim()
  if (!t) return null
  const n = Number(t)
  return Number.isFinite(n) ? n : null
}

async function copyWechat() {
  const text = wechatText.value
  if (!text.trim()) {
    copyHint.value = '暂无文本'
    return
  }
  try {
    await navigator.clipboard.writeText(text)
    copyHint.value = '已复制'
  } catch {
    copyHint.value = '复制失败'
  }
  window.setTimeout(() => {
    copyHint.value = null
  }, 1600)
}

watch(
  [images, products, recognizeHint],
  () => {
    scheduleSessionSave()
  },
  { deep: true },
)

function onPageHide() {
  flushSessionForUnload()
}

onMounted(async () => {
  window.addEventListener('pagehide', onPageHide)
  window.addEventListener('keydown', onPreviewKeydown)
  document.addEventListener('visibilitychange', () => {
    if (document.visibilityState === 'hidden') flushSessionForUnload()
  })

  try {
    const loaded = await loadPurchaseOcrSession()
    if (loaded && (loaded.meta.images.length > 0 || loaded.meta.products.length > 0 || loaded.meta.activeJobId)) {
      images.value = hydratePurchaseImages(loaded.meta.images, loaded.blobs)
      products.value = loaded.meta.products
      recognizeHint.value = loaded.meta.recognizeHint ?? null
      activeJobId.value = loaded.meta.activeJobId ?? null
      const when = formatSessionRestoredAt(
        loaded.meta.updatedAt,
        locale.value === 'en' ? 'en-US' : 'zh-CN',
      )
      const missing = images.value.filter((i) => i.cacheMissing || !i.previewUrl).length
      sessionHint.value = missing
        ? `已恢复上次会话（${when}）：商品结果已保留；有 ${missing} 张图缓存缺失（不会自动要求重新识别）。`
        : `已恢复上次会话（${when}）。`
      if (activeJobId.value) {
        sessionHint.value += ` 正在续接服务端任务 ${activeJobId.value.slice(0, 8)}…`
      } else {
        sessionHint.value += ' 若要整页重来，请点「重新开始」。'
      }
    }
  } catch {
    sessionHint.value = null
  } finally {
    sessionReady.value = true
    if (hasSessionWork.value || activeJobId.value) {
      void persistSession()
    }
    if (activeJobId.value) {
      startPolling()
    }
  }

  try {
    const status = await fetchPurchaseOcrStatus()
    ocrConfigHint.value = status.configured
      ? `OCR 已配置（模型 ${status.model || '未知'}），无需登录`
      : '后端未配置 PURCHASE_OCR_API_KEY，识别会失败。请在环境变量中设置后重启后端。'
  } catch {
    ocrConfigHint.value = '无法读取 OCR 配置状态（请确认后端可用）。'
  }
})

onBeforeUnmount(() => {
  window.removeEventListener('pagehide', onPageHide)
  window.removeEventListener('keydown', onPreviewKeydown)
  stopPolling()
  flushSessionForUnload()
  revokeAllPreviewUrls(images.value)
})
</script>

<template>
  <section class="page-shell page-shell-wide po">
    <RouterLink to="/tools" class="page-back-link">{{ t('common.backToTools') }}</RouterLink>

    <header class="po-top">
      <div>
        <p class="page-kicker">{{ t('pages.purchaseOcr.kicker') }}</p>
        <h1 class="page-title">{{ t('pages.purchaseOcr.title') }}</h1>
        <p class="page-lead">
          {{ t('pages.purchaseOcr.lead') }}
        </p>
        <p v-if="ocrConfigHint" class="po-config-hint">{{ ocrConfigHint }}</p>
        <p v-if="sessionHint" class="po-session-hint">{{ sessionHint }}</p>
      </div>
      <div class="po-top__actions">
        <button type="button" class="po-btn" :disabled="recognizing" @click="openFilePicker">
          添加图片
        </button>
        <button
          type="button"
          class="po-btn po-btn--primary"
          :disabled="recognizing || !images.length"
          @click="startRecognize"
        >
          {{ recognizeButtonLabel }}
        </button>
        <button
          type="button"
          class="po-btn po-btn--danger"
          :disabled="recognizing || !hasSessionWork"
          @click="restartSession"
        >
          重新开始
        </button>
      </div>
    </header>

    <input
      ref="fileInput"
      class="po-hidden"
      type="file"
      accept="image/jpeg,image/png,image/webp,image/gif,.jpg,.jpeg,.png"
      multiple
      @change="onFilesSelected"
    />

    <!-- Upload zone (阶段二：顺序 / 缩略图 / 预览 / 删除) -->
    <section
      class="po-card po-drop"
      :class="{ 'is-over': dragOver }"
      @dragenter.prevent="dragOver = true"
      @dragover.prevent="dragOver = true"
      @dragleave.prevent="dragOver = false"
      @drop.prevent="onDrop"
    >
      <p class="po-drop__title">拖拽图片到此处，或点击「添加图片」</p>
      <p class="po-drop__hint">
        支持 JPG / JPEG / PNG（及 WebP/GIF）；一次多选或多次追加；列表顺序严格等于上传顺序；点缩略图可预览原图。
      </p>

      <ul v-if="images.length" class="po-thumbs">
        <li v-for="img in images" :key="img.id" class="po-thumb">
          <button
            type="button"
            class="po-thumb__preview"
            :title="img.previewUrl ? '点击放大预览' : '本地缓存缺失'"
            @click="openPreview(img)"
          >
            <img
              v-if="img.previewUrl"
              :src="img.previewUrl"
              :alt="`图片 ${img.index}`"
              @error="onThumbError(img)"
            />
            <span v-else class="po-thumb__missing">无缓存</span>
            <span class="po-thumb__badge">{{ img.index }}</span>
          </button>
          <p class="po-thumb__name" :title="img.file.name">{{ img.file.name }}</p>
          <div class="po-thumb__meta">
            <span :class="['po-pill', `is-${img.status}`]">{{ statusLabel[img.status] }}</span>
            <button type="button" class="po-link muted" :disabled="recognizing" @click="removeImage(img.id)">
              删除
            </button>
          </div>
          <p v-if="img.errorMessage" class="po-thumb__err">{{ img.errorMessage }}</p>
          <p v-else-if="img.warnings?.length" class="po-thumb__warn">{{ img.warnings[0] }}</p>
        </li>
      </ul>
      <p v-else class="po-empty">还没有图片。请先添加进货单照片。</p>
      <p v-if="uploadHint" class="po-hint">{{ uploadHint }}</p>
      <p v-if="recognizeHint" class="po-hint">{{ recognizeHint }}</p>
    </section>

    <!-- Products -->
    <section class="po-card">
      <div class="po-card__head">
        <h2>识别结果（按图片顺序）</h2>
        <span class="po-muted">{{ products.length }} 条</span>
      </div>

      <p v-if="!products.length" class="po-empty">上传并识别后，商品卡片会显示在这里。</p>

      <article v-for="product in products" :key="product.id" class="po-product">
        <div class="po-product__head">
          <strong>图 {{ product.sourceImageIndex }}</strong>
          <span :class="['po-pill', `is-${product.status}`]">{{ statusLabel[product.status] }}</span>
          <button type="button" class="po-link" @click="markConfirmed(product)">标记已确认</button>
        </div>

        <div class="po-form-grid">
          <label class="po-field">
            商品名称
            <input v-model="product.productName" type="text" />
          </label>
          <label class="po-field">
            物料批号
            <input v-model="product.productCode" type="text" placeholder="票面「物料批号」，非物料编号" />
            <button
              v-if="looksLikeJMisreadAsOne(product.productCode)"
              type="button"
              class="po-link po-code-fix"
              @click="fixLeadingOneToJ(product)"
            >
              疑似 j→1 误识，一键改为 j{{ product.productCode.slice(1) }}
            </button>
          </label>
          <label class="po-field">
            总重量
            <input
              :value="product.totalWeight ?? ''"
              type="number"
              step="any"
              min="0"
              @input="
                product.totalWeight = parseNullableNumber(
                  ($event.target as HTMLInputElement).value,
                )
              "
            />
          </label>
          <label class="po-field">
            单位
            <input v-model="product.weightUnit" type="text" />
          </label>
        </div>

        <div class="po-packages">
          <div class="po-packages__head">
            <h3>包装明细</h3>
            <button type="button" class="po-btn po-btn--sm" @click="addPackage(product)">添加规格</button>
          </div>
          <div v-for="line in product.packages" :key="line.id" class="po-pkg-row">
            <label class="po-field">
              每袋重量
              <input
                :value="line.weight ?? ''"
                type="number"
                step="any"
                min="0"
                @input="
                  line.weight = parseNullableNumber(($event.target as HTMLInputElement).value)
                "
              />
            </label>
            <label class="po-field">
              单位
              <input v-model="line.unit" type="text" />
            </label>
            <label class="po-field">
              袋数
              <input
                :value="line.quantity ?? ''"
                type="number"
                step="1"
                min="0"
                @input="
                  line.quantity = parseNullableNumber(($event.target as HTMLInputElement).value)
                "
              />
            </label>
            <div class="po-pkg-row__actions">
              <button type="button" class="po-link muted" @click="movePackage(product, line.id, -1)">上移</button>
              <button type="button" class="po-link muted" @click="movePackage(product, line.id, 1)">下移</button>
              <button type="button" class="po-link muted" @click="removePackage(product, line.id)">删除</button>
            </div>
          </div>
        </div>

        <p
          v-if="weightByProductId[product.id]"
          class="po-weight"
          :class="{
            'is-ok': weightByProductId[product.id]?.ok === true,
            'is-bad': weightByProductId[product.id]?.ok === false,
            'is-soft': weightByProductId[product.id]?.ok == null,
          }"
        >
          <template v-if="weightByProductId[product.id]?.ok === true">
            重量校验通过（包装合计
            {{ weightByProductId[product.id]?.packageSum }}{{ weightByProductId[product.id]?.unit }}）
          </template>
          <template v-else-if="weightByProductId[product.id]?.ok === false">
            重量不一致：{{ weightByProductId[product.id]?.message }}（系统不会自动改数）
          </template>
          <template v-else>{{ weightByProductId[product.id]?.message }}</template>
        </p>
      </article>
    </section>

    <!-- WeChat text -->
    <section class="po-card">
      <div class="po-card__head">
        <h2>微信文本</h2>
        <button type="button" class="po-btn po-btn--primary" @click="copyWechat">
          {{ copyHint ?? '复制微信文本' }}
        </button>
      </div>
      <pre class="po-wechat">{{ wechatText || '（修改商品后此处实时更新）' }}</pre>
    </section>

    <!-- Lightbox: teleport so shell stacking / overflow cannot block it -->
    <Teleport to="body">
      <div
        v-if="previewImage"
        class="po-lightbox"
        role="dialog"
        aria-modal="true"
        :aria-label="`预览图片 ${previewImage.index}`"
        @click.self="closePreview"
      >
        <figure class="po-lightbox__panel" @click.stop>
          <img :src="previewImage.previewUrl" :alt="`预览 ${previewImage.index}`" />
          <figcaption>
            <span>图片 {{ previewImage.index }} · {{ previewImage.file.name }}</span>
            <button type="button" class="po-link" @click="closePreview">关闭</button>
          </figcaption>
          <pre v-if="previewImage.rawOcrText" class="po-raw">{{ previewImage.rawOcrText }}</pre>
        </figure>
      </div>
    </Teleport>
  </section>
</template>

<style scoped>
.po {
  max-width: 68rem;
}

.po-top {
  display: flex;
  flex-wrap: wrap;
  justify-content: space-between;
  gap: 1rem;
  align-items: flex-end;
  margin-bottom: 1rem;
}

.po-config-hint {
  margin: 0.45rem 0 0;
  font-size: 0.78rem;
  color: var(--color-fg-muted);
}

.po-session-hint {
  margin: 0.4rem 0 0;
  font-size: 0.78rem;
  color: color-mix(in srgb, var(--color-accent) 75%, var(--color-fg));
}

.po-top__actions {
  display: flex;
  flex-wrap: wrap;
  gap: 0.5rem;
}

.po-hidden {
  display: none;
}

.po-card {
  margin-bottom: 0.85rem;
  padding: 1.1rem;
  border-radius: 1.1rem;
  border: 1px solid var(--color-border);
  background: var(--glass-panel-bg);
  backdrop-filter: var(--glass-blur);
  box-shadow: var(--glass-shadow);
}

.po-card__head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 0.75rem;
  margin-bottom: 0.85rem;
}

.po-card__head h2 {
  margin: 0;
  font-family: var(--font-display);
  font-size: 1.05rem;
}

.po-drop.is-over {
  border-color: color-mix(in srgb, var(--color-accent) 50%, var(--color-border));
  background: color-mix(in srgb, var(--color-accent) 8%, var(--glass-panel-bg));
}

.po-drop__title {
  margin: 0;
  font-weight: 600;
}

.po-drop__hint,
.po-muted,
.po-empty,
.po-hint {
  color: var(--color-fg-muted);
  font-size: 0.82rem;
}

.po-thumbs {
  list-style: none;
  margin: 0.9rem 0 0;
  padding: 0;
  display: grid;
  gap: 0.75rem;
  grid-template-columns: repeat(auto-fill, minmax(140px, 1fr));
}

.po-thumb {
  border: 1px solid var(--color-border);
  border-radius: 0.85rem;
  padding: 0.5rem;
  background: color-mix(in srgb, var(--color-fg) 4%, transparent);
}

.po-thumb__preview {
  position: relative;
  display: block;
  width: 100%;
  padding: 0;
  border: 0;
  background: none;
  cursor: pointer;
  border-radius: 0.55rem;
  overflow: hidden;
}

.po-thumb__preview img {
  display: block;
  width: 100%;
  aspect-ratio: 4 / 3;
  object-fit: cover;
}

.po-thumb__missing {
  display: grid;
  place-items: center;
  width: 100%;
  aspect-ratio: 4 / 3;
  font-size: 0.7rem;
  color: var(--color-fg-muted);
  background: color-mix(in srgb, var(--color-bg-muted) 70%, transparent);
}

.po-thumb__badge {
  position: absolute;
  left: 0.35rem;
  top: 0.35rem;
  min-width: 1.4rem;
  padding: 0.1rem 0.35rem;
  border-radius: 999px;
  background: color-mix(in srgb, var(--color-accent) 85%, #000);
  color: #fff;
  font-size: 0.72rem;
  font-weight: 700;
}

.po-thumb__name {
  margin: 0.35rem 0 0;
  font-size: 0.68rem;
  color: var(--color-fg-muted);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.po-thumb__meta {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-top: 0.35rem;
  gap: 0.35rem;
}

.po-thumb__err {
  margin: 0.35rem 0 0;
  font-size: 0.72rem;
  color: #b91c1c;
}

.po-thumb__warn {
  margin: 0.35rem 0 0;
  font-size: 0.72rem;
  color: #b45309;
}

.po-pill {
  font-size: 0.68rem;
  padding: 0.15rem 0.45rem;
  border-radius: 999px;
  border: 1px solid var(--color-border);
  color: var(--color-fg-muted);
}

.po-pill.is-done,
.po-pill.is-success,
.po-pill.is-confirmed {
  color: #047857;
  border-color: color-mix(in srgb, #047857 40%, var(--color-border));
}

.po-pill.is-failed {
  color: #b91c1c;
  border-color: color-mix(in srgb, #b91c1c 40%, var(--color-border));
}

.po-pill.is-uncertain,
.po-pill.is-recognizing {
  color: #b45309;
  border-color: color-mix(in srgb, #b45309 40%, var(--color-border));
}

.po-product {
  margin-top: 0.85rem;
  padding: 0.85rem;
  border-radius: 0.9rem;
  border: 1px solid var(--color-border);
  background: color-mix(in srgb, var(--color-fg) 3%, transparent);
}

.po-product__head {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 0.55rem;
  margin-bottom: 0.65rem;
}

.po-form-grid {
  display: grid;
  gap: 0.65rem;
  grid-template-columns: 1fr 1fr;
}

@media (max-width: 640px) {
  .po-form-grid {
    grid-template-columns: 1fr;
  }
}

.po-field {
  display: block;
  font-size: 0.75rem;
  color: var(--color-fg-muted);
}

.po-field input {
  display: block;
  width: 100%;
  margin-top: 0.28rem;
  border-radius: 0.55rem;
  border: 1px solid var(--color-border);
  background: var(--glass-panel-bg-strong);
  color: var(--color-fg);
  padding: 0.45rem 0.6rem;
}

.po-packages {
  margin-top: 0.75rem;
}

.po-packages__head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 0.45rem;
}

.po-packages__head h3 {
  margin: 0;
  font-size: 0.88rem;
}

.po-pkg-row {
  display: grid;
  gap: 0.5rem;
  grid-template-columns: 1fr 0.7fr 0.7fr auto;
  align-items: end;
  margin-bottom: 0.45rem;
}

@media (max-width: 720px) {
  .po-pkg-row {
    grid-template-columns: 1fr 1fr;
  }
}

.po-pkg-row__actions {
  display: flex;
  flex-wrap: wrap;
  gap: 0.35rem;
  padding-bottom: 0.35rem;
}

.po-weight {
  margin: 0.65rem 0 0;
  padding: 0.5rem 0.65rem;
  border-radius: 0.65rem;
  font-size: 0.78rem;
  border: 1px solid var(--color-border);
}

.po-weight.is-ok {
  color: #047857;
  border-color: color-mix(in srgb, #047857 35%, var(--color-border));
  background: color-mix(in srgb, #047857 8%, transparent);
}

.po-weight.is-bad {
  color: #b91c1c;
  border-color: color-mix(in srgb, #b91c1c 35%, var(--color-border));
  background: color-mix(in srgb, #b91c1c 8%, transparent);
}

.po-weight.is-soft {
  color: var(--color-fg-muted);
}

.po-wechat {
  margin: 0;
  padding: 0.85rem;
  border-radius: 0.75rem;
  border: 1px solid var(--color-border);
  background: color-mix(in srgb, var(--color-fg) 4%, transparent);
  white-space: pre-wrap;
  word-break: break-word;
  font-size: 0.82rem;
  line-height: 1.5;
  min-height: 6rem;
  color: var(--color-fg);
}

.po-btn {
  border-radius: 0.55rem;
  border: 1px solid var(--color-border);
  background: var(--glass-panel-bg-strong);
  color: var(--color-fg);
  padding: 0.45rem 0.85rem;
  font-size: 0.82rem;
  cursor: pointer;
}

.po-btn:disabled {
  opacity: 0.55;
  cursor: not-allowed;
}

.po-btn--primary {
  border-color: color-mix(in srgb, var(--color-accent) 45%, var(--color-border));
  background: color-mix(in srgb, var(--color-accent) 16%, var(--glass-panel-bg-strong));
  color: var(--color-accent);
  font-weight: 600;
}

.po-btn--danger {
  border-color: color-mix(in srgb, #b91c1c 40%, var(--color-border));
  color: #fca5a5;
}

.po-btn--sm {
  padding: 0.3rem 0.55rem;
  font-size: 0.75rem;
}

.po-link {
  border: 0;
  background: none;
  color: var(--color-accent);
  cursor: pointer;
  font-size: 0.78rem;
  padding: 0;
}

.po-link.muted {
  color: var(--color-fg-muted);
}

.po-code-fix {
  display: block;
  margin-top: 0.35rem;
  text-align: left;
  font-size: 0.72rem;
}

</style>

<!-- Unscoped: Teleport(to=body) lightbox must not depend on scoped data attrs -->
<style>
.po-lightbox {
  position: fixed;
  inset: 0;
  z-index: 10000;
  background: rgba(0, 0, 0, 0.72);
  display: grid;
  place-items: center;
  padding: 1rem;
}

.po-lightbox__panel {
  margin: 0;
  max-width: min(960px, 100%);
  max-height: 92vh;
  overflow: auto;
  background: var(--glass-panel-bg-strong, #12101c);
  border-radius: 1rem;
  border: 1px solid var(--color-border, rgba(255, 255, 255, 0.14));
  padding: 0.75rem;
  box-shadow: 0 24px 64px rgba(0, 0, 0, 0.45);
}

.po-lightbox__panel img {
  display: block;
  max-width: 100%;
  max-height: 78vh;
  width: auto;
  height: auto;
  margin: 0 auto;
  border-radius: 0.5rem;
  object-fit: contain;
}

.po-lightbox__panel figcaption {
  display: flex;
  justify-content: space-between;
  gap: 1rem;
  align-items: center;
  margin-top: 0.55rem;
  color: var(--color-fg-muted, rgba(244, 242, 255, 0.68));
  font-size: 0.82rem;
}

.po-lightbox__panel .po-link {
  border: 0;
  background: none;
  color: var(--color-accent, #c4b5fd);
  cursor: pointer;
  font-size: 0.78rem;
  padding: 0;
}

.po-lightbox .po-raw {
  margin: 0.65rem 0 0;
  padding: 0.55rem;
  font-size: 0.7rem;
  white-space: pre-wrap;
  word-break: break-word;
  color: var(--color-fg-muted, rgba(244, 242, 255, 0.68));
  border-top: 1px solid var(--color-border, rgba(255, 255, 255, 0.14));
}
</style>
