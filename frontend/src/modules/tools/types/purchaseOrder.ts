export type PurchaseImageStatus = 'queued' | 'recognizing' | 'done' | 'failed'

export type ProductStatus = 'success' | 'uncertain' | 'failed' | 'confirmed'

export type PurchaseImage = {
  id: string
  /** 1-based display order; recomputed after delete */
  index: number
  file: File
  previewUrl: string
  status: PurchaseImageStatus
  errorMessage?: string
  /** Soft warnings from OCR (does not imply total failure) */
  warnings?: string[]
  /** Raw OCR snapshot from backend for manual check */
  rawOcrText?: string
  /** Local image bytes missing (e.g. after refresh); keep OCR results, do not re-upload. */
  cacheMissing?: boolean
}

export type PackageLine = {
  id: string
  weight: number | null
  unit: string
  quantity: number | null
}

export type ProductRecord = {
  id: string
  sourceImageId: string
  sourceImageIndex: number
  productName: string
  productCode: string
  totalWeight: number | null
  weightUnit: string
  packages: PackageLine[]
  status: ProductStatus
}

export type WeightCheckResult = {
  packageSum: number | null
  totalWeight: number | null
  unit: string
  ok: boolean | null
  /** Human-readable mismatch detail when ok === false */
  message: string | null
}

/** Backend OCR product payload (before frontend id/source binding). */
export type OcrProductPayload = {
  productName?: string | null
  productCode?: string | null
  totalWeight?: number | null
  weightUnit?: string | null
  status?: string | null
  packages?: Array<{
    weight?: number | null
    unit?: string | null
    quantity?: number | null
  }> | null
}

export type OcrResponse = {
  products: OcrProductPayload[]
  rawText?: string | null
  warnings?: string[] | null
}
