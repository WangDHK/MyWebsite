import { markRaw } from 'vue'
import type {
  ProductRecord,
  PurchaseImage,
  PurchaseImageStatus,
} from '@/modules/tools/types/purchaseOrder'
import {
  resolvePurchaseImageFile,
  setPurchaseImageFile,
} from '@/modules/tools/utils/purchaseOrderImage'

const DB_NAME = 'jasper-purchase-ocr'
const DB_VERSION = 2
const STORE_META = 'meta'
const STORE_BLOBS = 'blobs'
const META_KEY = 'current'
const LS_KEY = 'jasper-purchase-ocr-session-v1'
/** Align with server ephemeral upload retention. */
export const PURCHASE_OCR_SESSION_MAX_AGE_MS = 24 * 60 * 60 * 1000

type ImageMeta = {
  id: string
  index: number
  fileName: string
  mimeType: string
  status: PurchaseImageStatus
  errorMessage?: string
  warnings?: string[]
  rawOcrText?: string
}

export type PurchaseOcrSessionMeta = {
  version: 2
  updatedAt: number
  products: ProductRecord[]
  images: ImageMeta[]
  recognizeHint?: string | null
  /** Server-side async OCR job; survives refresh while backend keeps working. */
  activeJobId?: string | null
}

/** Ids whose bytes are known to be in IDB for this page lifetime. */
const persistedBlobIds = new Set<string>()

function openDb(): Promise<IDBDatabase> {
  return new Promise((resolve, reject) => {
    const req = indexedDB.open(DB_NAME, DB_VERSION)
    req.onupgradeneeded = () => {
      const db = req.result
      if (!db.objectStoreNames.contains(STORE_META)) {
        db.createObjectStore(STORE_META)
      }
      if (!db.objectStoreNames.contains(STORE_BLOBS)) {
        db.createObjectStore(STORE_BLOBS)
      }
      if (db.objectStoreNames.contains('session')) {
        db.deleteObjectStore('session')
      }
    }
    req.onsuccess = () => resolve(req.result)
    req.onerror = () => reject(req.error ?? new Error('IndexedDB open failed'))
  })
}

function idbRequest<T>(req: IDBRequest<T>): Promise<T> {
  return new Promise((resolve, reject) => {
    req.onsuccess = () => resolve(req.result)
    req.onerror = () => reject(req.error ?? new Error('IndexedDB request failed'))
  })
}

function waitTx(tx: IDBTransaction): Promise<void> {
  return new Promise((resolve, reject) => {
    tx.oncomplete = () => resolve()
    tx.onerror = () => reject(tx.error ?? new Error('IndexedDB tx failed'))
    tx.onabort = () => reject(tx.error ?? new Error('IndexedDB tx aborted'))
  })
}

function isFresh(updatedAt: number): boolean {
  return Date.now() - updatedAt <= PURCHASE_OCR_SESSION_MAX_AGE_MS
}

function cloneProducts(products: ProductRecord[]): ProductRecord[] {
  return JSON.parse(JSON.stringify(products)) as ProductRecord[]
}

function toImageMeta(img: PurchaseImage, includeRawText: boolean): ImageMeta {
  return {
    id: img.id,
    index: img.index,
    fileName: img.file?.name || `image-${img.index}.jpg`,
    mimeType: img.file?.type || 'application/octet-stream',
    status: img.status === 'recognizing' ? 'queued' : img.status,
    errorMessage: img.errorMessage,
    warnings: img.warnings,
    rawOcrText: includeRawText ? img.rawOcrText : undefined,
  }
}

function buildMeta(input: {
  products: ProductRecord[]
  images: PurchaseImage[]
  recognizeHint?: string | null
  activeJobId?: string | null
  includeRawText: boolean
}): PurchaseOcrSessionMeta {
  return {
    version: 2,
    updatedAt: Date.now(),
    products: cloneProducts(input.products),
    images: input.images.map((img) => toImageMeta(img, input.includeRawText)),
    recognizeHint: input.recognizeHint ?? null,
    activeJobId: input.activeJobId ?? null,
  }
}

/** localStorage backup — omit bulky raw OCR text to avoid quota eviction. */
function writeLocalMeta(meta: PurchaseOcrSessionMeta): boolean {
  const slim: PurchaseOcrSessionMeta = {
    ...meta,
    images: meta.images.map((img) => ({
      ...img,
      rawOcrText: undefined,
      // Keep short errors only.
      errorMessage: img.errorMessage && img.errorMessage.length > 240
        ? `${img.errorMessage.slice(0, 240)}…`
        : img.errorMessage,
    })),
  }
  try {
    localStorage.setItem(LS_KEY, JSON.stringify(slim))
    return true
  } catch {
    // Quota: try products + bare image ids only.
    try {
      const bare: PurchaseOcrSessionMeta = {
        ...slim,
        recognizeHint: slim.recognizeHint?.slice(0, 200) ?? null,
        images: slim.images.map((img) => ({
          id: img.id,
          index: img.index,
          fileName: img.fileName,
          mimeType: img.mimeType,
          status: img.status,
        })),
      }
      localStorage.setItem(LS_KEY, JSON.stringify(bare))
      return true
    } catch {
      return false
    }
  }
}

function readLocalMeta(): PurchaseOcrSessionMeta | null {
  try {
    const raw = localStorage.getItem(LS_KEY)
    if (!raw) return null
    const parsed = JSON.parse(raw) as PurchaseOcrSessionMeta
    if (parsed?.version !== 2 || !Array.isArray(parsed.products) || !Array.isArray(parsed.images)) {
      return null
    }
    if (!isFresh(parsed.updatedAt)) {
      localStorage.removeItem(LS_KEY)
      return null
    }
    return parsed
  } catch {
    return null
  }
}

function clearLocalMeta(): void {
  try {
    localStorage.removeItem(LS_KEY)
  } catch {
    // ignore
  }
}

function isUsableMeta(meta: PurchaseOcrSessionMeta | null | undefined): meta is PurchaseOcrSessionMeta {
  return Boolean(
    meta &&
      meta.version === 2 &&
      Array.isArray(meta.products) &&
      Array.isArray(meta.images) &&
      isFresh(meta.updatedAt),
  )
}

/**
 * Merge LS + IDB meta.
 * Newer side is authoritative for membership (supports delete).
 * Older side only enriches fields / recovers products lost mid-write.
 */
export function mergeSessionMeta(
  a: PurchaseOcrSessionMeta | null,
  b: PurchaseOcrSessionMeta | null,
): PurchaseOcrSessionMeta | null {
  if (!a) return b
  if (!b) return a

  const newer = a.updatedAt >= b.updatedAt ? a : b
  const older = newer === a ? b : a

  const statusRank: Record<PurchaseImageStatus, number> = {
    queued: 0,
    recognizing: 1,
    failed: 2,
    done: 3,
  }
  const pickStatus = (
    left?: PurchaseImageStatus,
    right?: PurchaseImageStatus,
  ): PurchaseImageStatus => {
    const l = left ?? 'queued'
    const r = right ?? 'queued'
    return statusRank[l] >= statusRank[r] ? l : r
  }

  const olderById = new Map(older.images.map((img) => [img.id, img]))
  // Do NOT union image ids — a deleted image must stay deleted after refresh.
  const images: ImageMeta[] = newer.images.map((img, i) => {
    const prev = olderById.get(img.id)
    return {
      ...(prev ?? img),
      ...img,
      index: i + 1,
      rawOcrText: img.rawOcrText || prev?.rawOcrText,
      warnings: img.warnings?.length ? img.warnings : prev?.warnings,
      errorMessage: img.errorMessage || prev?.errorMessage,
      status: pickStatus(img.status, prev?.status),
    }
  })

  const imageIds = new Set(images.map((img) => img.id))
  const newerProducts = newer.products.filter((p) => imageIds.has(p.sourceImageId))
  const olderProducts = older.products.filter((p) => imageIds.has(p.sourceImageId))

  let products: ProductRecord[]
  if (newerProducts.length >= olderProducts.length) {
    products = newerProducts
  } else {
    // Newer meta may be a slim mid-flight write; recover products for still-present images.
    const byProductId = new Map<string, ProductRecord>()
    for (const p of olderProducts) byProductId.set(p.id, p)
    for (const p of newerProducts) byProductId.set(p.id, p)
    products = [...byProductId.values()]
  }

  return {
    version: 2,
    updatedAt: Math.max(a.updatedAt, b.updatedAt),
    products: cloneProducts(products),
    images,
    recognizeHint: newer.recognizeHint ?? older.recognizeHint ?? null,
    activeJobId:
      newer.activeJobId !== undefined && newer.activeJobId !== null
        ? newer.activeJobId
        : (older.activeJobId ?? null),
  }
}

async function fileToArrayBuffer(file: Blob): Promise<ArrayBuffer> {
  return file.arrayBuffer()
}

/** Persist one image's bytes immediately (call when user adds images). */
export async function persistImageBlob(imageId: string, file: File): Promise<boolean> {
  if (!file || file.size <= 0) return false
  try {
    const buffer = await fileToArrayBuffer(file)
    if (buffer.byteLength <= 0) return false
    const db = await openDb()
    try {
      const tx = db.transaction([STORE_BLOBS], 'readwrite')
      tx.objectStore(STORE_BLOBS).put(buffer, imageId)
      await waitTx(tx)
      persistedBlobIds.add(imageId)
      setPurchaseImageFile(imageId, file)
      return true
    } finally {
      db.close()
    }
  } catch {
    return false
  }
}

export async function persistImageBlobs(images: PurchaseImage[]): Promise<number> {
  let saved = 0
  for (const img of images) {
    if (persistedBlobIds.has(img.id)) {
      saved++
      continue
    }
    const file = resolvePurchaseImageFile(img)
    if (!file) continue
    if (await persistImageBlob(img.id, file)) saved++
  }
  return saved
}

export async function deleteImageBlob(imageId: string): Promise<void> {
  persistedBlobIds.delete(imageId)
  try {
    const db = await openDb()
    try {
      const tx = db.transaction([STORE_BLOBS], 'readwrite')
      tx.objectStore(STORE_BLOBS).delete(imageId)
      await waitTx(tx)
    } finally {
      db.close()
    }
  } catch {
    // ignore
  }
}

export async function loadPurchaseOcrSession(): Promise<{
  meta: PurchaseOcrSessionMeta
  blobs: Map<string, ArrayBuffer>
} | null> {
  const local = readLocalMeta()
  let idbMeta: PurchaseOcrSessionMeta | null = null
  const blobs = new Map<string, ArrayBuffer>()

  try {
    const db = await openDb()
    try {
      const tx = db.transaction([STORE_META, STORE_BLOBS], 'readonly')
      const raw = (await idbRequest(
        tx.objectStore(STORE_META).get(META_KEY),
      )) as PurchaseOcrSessionMeta | undefined
      if (isUsableMeta(raw)) {
        idbMeta = raw
      }

      const blobStore = tx.objectStore(STORE_BLOBS)
      // Load all blobs we may need from either meta source.
      const ids = new Set<string>()
      for (const img of local?.images ?? []) ids.add(img.id)
      for (const img of idbMeta?.images ?? []) ids.add(img.id)
      // Also scan keys in case meta merge needs them later.
      const keys = (await idbRequest(blobStore.getAllKeys())) as IDBValidKey[]
      for (const key of keys) ids.add(String(key))

      for (const id of ids) {
        const buf = (await idbRequest(blobStore.get(id))) as ArrayBuffer | undefined
        if (buf && buf.byteLength > 0) {
          blobs.set(id, buf)
          persistedBlobIds.add(id)
        }
      }
      await waitTx(tx)
    } finally {
      db.close()
    }
  } catch {
    // IDB unavailable — still restore from localStorage.
  }

  const meta = mergeSessionMeta(
    isUsableMeta(local) ? local : null,
    isUsableMeta(idbMeta) ? idbMeta : null,
  )
  if (!meta) return null

  // Drop blob keys not referenced by merged meta from the returned map only.
  const keep = new Set(meta.images.map((i) => i.id))
  for (const id of [...blobs.keys()]) {
    if (!keep.has(id)) blobs.delete(id)
  }

  return { meta, blobs }
}

export async function savePurchaseOcrSession(input: {
  products: ProductRecord[]
  images: PurchaseImage[]
  recognizeHint?: string | null
  activeJobId?: string | null
}): Promise<void> {
  const imageSnapshot = input.images.slice()

  if (!imageSnapshot.length && !input.products.length) {
    await clearPurchaseOcrSession()
    return
  }

  // Full meta for IDB (includes raw OCR text for manual check after refresh).
  const idbMeta = buildMeta({
    products: input.products,
    images: imageSnapshot,
    recognizeHint: input.recognizeHint,
    activeJobId: input.activeJobId,
    includeRawText: true,
  })

  // Sync LS first so refresh mid-flight still has products/status.
  writeLocalMeta(idbMeta)

  // Fast meta write (do not wait on reading every image buffer first).
  try {
    const db = await openDb()
    try {
      const tx = db.transaction([STORE_META, STORE_BLOBS], 'readwrite')
      tx.objectStore(STORE_META).put(idbMeta, META_KEY)

      const keep = new Set(imageSnapshot.map((i) => i.id))
      const blobStore = tx.objectStore(STORE_BLOBS)
      const keys = (await idbRequest(blobStore.getAllKeys())) as IDBValidKey[]
      for (const key of keys) {
        if (!keep.has(String(key))) {
          blobStore.delete(key)
          persistedBlobIds.delete(String(key))
        }
      }
      await waitTx(tx)
    } finally {
      db.close()
    }
  } catch {
    // LS already saved
  }

  // Ensure every image with local bytes is in IDB (skips ones already persisted).
  await persistImageBlobs(imageSnapshot)
}

export async function clearPurchaseOcrSession(): Promise<void> {
  clearLocalMeta()
  persistedBlobIds.clear()
  try {
    const db = await openDb()
    try {
      const tx = db.transaction([STORE_META, STORE_BLOBS], 'readwrite')
      tx.objectStore(STORE_META).delete(META_KEY)
      tx.objectStore(STORE_BLOBS).clear()
      await waitTx(tx)
    } finally {
      db.close()
    }
  } catch {
    // ignore
  }
}

/** Rebuild in-memory PurchaseImage list (new object URLs). */
export function hydratePurchaseImages(
  meta: ImageMeta[],
  blobs: Map<string, ArrayBuffer>,
): PurchaseImage[] {
  return meta
    .slice()
    .sort((a, b) => a.index - b.index)
    .map((item, i) => {
      const buffer = blobs.get(item.id)
      const hasBytes = Boolean(buffer && buffer.byteLength > 0)
      const blob = hasBytes
        ? new Blob([new Uint8Array(buffer!)], {
            type: item.mimeType || 'application/octet-stream',
          })
        : new Blob([], { type: item.mimeType || 'application/octet-stream' })
      const file = markRaw(
        new File([blob], item.fileName, {
          type: item.mimeType || 'application/octet-stream',
          lastModified: Date.now(),
        }),
      )
      if (hasBytes) {
        setPurchaseImageFile(item.id, file)
        persistedBlobIds.add(item.id)
      }

      const cacheMissing = !hasBytes
      return {
        id: item.id,
        index: i + 1,
        file,
        previewUrl: hasBytes ? URL.createObjectURL(file) : '',
        status: item.status,
        cacheMissing,
        errorMessage: cacheMissing
          ? item.errorMessage ||
            (item.status === 'done'
              ? '本地图片缓存缺失，识别结果已保留；若要重识别请重新添加该图'
              : '本地图片缓存缺失，请重新添加该图后再识别')
          : item.errorMessage,
        warnings: item.warnings,
        rawOcrText: item.rawOcrText,
      }
    })
}

export function formatSessionRestoredAt(updatedAt: number, locale = 'zh-CN'): string {
  try {
    return new Date(updatedAt).toLocaleString(locale, {
      month: '2-digit',
      day: '2-digit',
      hour: '2-digit',
      minute: '2-digit',
    })
  } catch {
    return new Date(updatedAt).toISOString()
  }
}
