import { markRaw } from 'vue'
import type { PurchaseImage } from '@/modules/tools/types/purchaseOrder'
import { createId } from '@/modules/tools/utils/purchaseOrderId'

const ACCEPT = new Set(['image/jpeg', 'image/jpg', 'image/png', 'image/webp', 'image/gif'])

/** Non-reactive File bytes keyed by image id — survives Vue proxy / reindex copies. */
const fileStore = new Map<string, File>()

export function isAcceptedImageFile(file: File): boolean {
  if (ACCEPT.has(file.type.toLowerCase())) return true
  const name = file.name.toLowerCase()
  return /\.(jpe?g|png|webp|gif)$/.test(name)
}

export function getPurchaseImageFile(imageId: string): File | undefined {
  return fileStore.get(imageId)
}

export function setPurchaseImageFile(imageId: string, file: File): void {
  if (file.size > 0) {
    fileStore.set(imageId, markRaw(file))
  } else {
    fileStore.delete(imageId)
  }
}

export function clearPurchaseImageFiles(imageIds?: Iterable<string>): void {
  if (!imageIds) {
    fileStore.clear()
    return
  }
  for (const id of imageIds) {
    fileStore.delete(id)
  }
}

/** Prefer store File; fall back to image.file when still valid. */
export function resolvePurchaseImageFile(image: PurchaseImage): File | null {
  const stored = fileStore.get(image.id)
  if (stored && stored.size > 0) return stored
  if (image.file && image.file.size > 0) {
    fileStore.set(image.id, markRaw(image.file))
    return image.file
  }
  return null
}

export function isPurchaseImageReady(image: PurchaseImage): boolean {
  return resolvePurchaseImageFile(image) != null
}

export function recreatePreviewUrl(image: PurchaseImage): boolean {
  const file = resolvePurchaseImageFile(image)
  if (!file) {
    image.previewUrl = ''
    return false
  }
  if (image.previewUrl) {
    try {
      URL.revokeObjectURL(image.previewUrl)
    } catch {
      // ignore
    }
  }
  image.file = file
  image.previewUrl = URL.createObjectURL(file)
  image.cacheMissing = false
  if (image.errorMessage?.includes('缓存缺失')) {
    image.errorMessage = undefined
  }
  return true
}

export function createPurchaseImage(file: File, index: number): PurchaseImage {
  const id = createId('img')
  const rawFile = markRaw(file)
  fileStore.set(id, rawFile)
  return {
    id,
    index,
    file: rawFile,
    previewUrl: URL.createObjectURL(rawFile),
    status: 'queued',
    cacheMissing: false,
  }
}

export type AppendImagesResult = {
  images: PurchaseImage[]
  added: number
  skipped: number
}

/** Append files in selection order; skip non-images. */
export function appendImageFiles(
  existing: PurchaseImage[],
  files: FileList | File[],
): AppendImagesResult {
  const all = Array.from(files)
  const list = all.filter(isAcceptedImageFile)
  const next = [...existing]
  for (const file of list) {
    next.push(createPurchaseImage(file, next.length + 1))
  }
  return {
    images: reindexImages(next),
    added: list.length,
    skipped: all.length - list.length,
  }
}

export function removePurchaseImage(
  images: PurchaseImage[],
  imageId: string,
): PurchaseImage[] {
  const target = images.find((i) => i.id === imageId)
  if (target) {
    if (target.previewUrl) {
      try {
        URL.revokeObjectURL(target.previewUrl)
      } catch {
        // ignore
      }
    }
    fileStore.delete(imageId)
  }
  // Keep object identity for remaining images (do not recreate / revoke their URLs).
  const next = images.filter((i) => i.id !== imageId)
  next.forEach((img, i) => {
    img.index = i + 1
  })
  return next
}

export function reindexImages(images: PurchaseImage[]): PurchaseImage[] {
  images.forEach((img, i) => {
    img.index = i + 1
  })
  return images
}

export function revokeAllPreviewUrls(images: PurchaseImage[]): void {
  for (const img of images) {
    if (img.previewUrl) {
      try {
        URL.revokeObjectURL(img.previewUrl)
      } catch {
        // ignore
      }
    }
    img.previewUrl = ''
  }
  fileStore.clear()
}
