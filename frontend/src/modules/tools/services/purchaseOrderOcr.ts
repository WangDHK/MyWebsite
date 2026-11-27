import http from '@/services/http'
import type { OcrProductPayload, OcrResponse } from '@/modules/tools/types/purchaseOrder'

export type OcrStatusResponse = {
  configured: boolean
  model: string
  baseUrlSet: boolean
}

export type OcrJobImageStatus = {
  imageId: string
  index: number
  fileName: string
  status: 'queued' | 'running' | 'done' | 'failed' | string
  errorMessage?: string | null
  rawText?: string | null
  warnings?: string[] | null
  products: OcrProductPayload[]
}

export type OcrJobStatus = {
  jobId: string
  status: 'queued' | 'running' | 'completed' | 'failed' | string
  total: number
  completed: number
  failed: number
  currentIndex: number
  updatedAtEpochMs: number
  images: OcrJobImageStatus[]
}

/** Whether backend OCR key/model is configured. */
export async function fetchPurchaseOcrStatus(): Promise<OcrStatusResponse> {
  const { data } = await http.get<OcrStatusResponse>('/tools/purchase-orders/ocr/status')
  return {
    configured: Boolean(data?.configured),
    model: data?.model ?? '',
    baseUrlSet: Boolean(data?.baseUrlSet),
  }
}

/** Start async OCR job for selected images; pass clientImageIds to merge results after refresh. */
export async function createPurchaseOcrJob(
  items: Array<{ file: File; clientImageId: string }>,
): Promise<{ jobId: string }> {
  const form = new FormData()
  for (const item of items) {
    form.append('files', item.file)
    form.append('clientImageIds', item.clientImageId)
  }

  const { data } = await http.post<{ jobId: string }>('/tools/purchase-orders/ocr/jobs', form, {
    timeout: 180_000,
    transformRequest: [
      (payload, headers) => {
        if (payload instanceof FormData) {
          delete headers['Content-Type']
        }
        return payload
      },
    ],
  })

  if (!data?.jobId) {
    throw new Error('创建识别任务失败：未返回 jobId')
  }
  return { jobId: data.jobId }
}

export async function fetchPurchaseOcrJob(jobId: string): Promise<OcrJobStatus> {
  const { data } = await http.get<OcrJobStatus>(`/tools/purchase-orders/ocr/jobs/${jobId}`, {
    timeout: 30_000,
  })
  return {
    jobId: data.jobId,
    status: data.status,
    total: data.total ?? 0,
    completed: data.completed ?? 0,
    failed: data.failed ?? 0,
    currentIndex: data.currentIndex ?? 0,
    updatedAtEpochMs: data.updatedAtEpochMs ?? Date.now(),
    images: Array.isArray(data.images)
      ? data.images.map((img) => ({
          imageId: img.imageId,
          index: img.index,
          fileName: img.fileName,
          status: img.status,
          errorMessage: img.errorMessage,
          rawText: img.rawText,
          warnings: img.warnings ?? [],
          products: Array.isArray(img.products) ? img.products : [],
        }))
      : [],
  }
}

export async function deletePurchaseOcrJob(jobId: string): Promise<void> {
  await http.delete(`/tools/purchase-orders/ocr/jobs/${jobId}`, { timeout: 15_000 })
}

/** Legacy single-image OCR. */
export async function recognizePurchaseOrderImage(file: File): Promise<OcrResponse> {
  const form = new FormData()
  form.append('file', file)

  const { data } = await http.post<OcrResponse>('/tools/purchase-orders/ocr', form, {
    timeout: 120_000,
    transformRequest: [
      (payload, headers) => {
        if (payload instanceof FormData) {
          delete headers['Content-Type']
        }
        return payload
      },
    ],
  })

  return {
    products: Array.isArray(data?.products) ? data.products : [],
    rawText: data?.rawText ?? null,
    warnings: data?.warnings ?? [],
  }
}
