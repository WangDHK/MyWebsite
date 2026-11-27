import type {
  OcrProductPayload,
  PackageLine,
  ProductRecord,
  ProductStatus,
  PurchaseImage,
} from '@/modules/tools/types/purchaseOrder'
import { createId } from '@/modules/tools/utils/purchaseOrderId'
import { sanitizeProductName } from '@/modules/tools/utils/purchaseOrderName'

function mapStatus(raw: string | null | undefined): ProductStatus {
  switch ((raw ?? '').toLowerCase()) {
    case 'success':
      return 'success'
    case 'failed':
      return 'failed'
    case 'confirmed':
      return 'confirmed'
    case 'uncertain':
    default:
      return 'uncertain'
  }
}

function mapPackages(payload: OcrProductPayload): PackageLine[] {
  const list = payload.packages ?? []
  return list.map((p) => ({
    id: createId('pkg'),
    weight: p.weight == null || !Number.isFinite(Number(p.weight)) ? null : Number(p.weight),
    unit: (p.unit && String(p.unit).trim()) || 'kg',
    quantity:
      p.quantity == null || !Number.isFinite(Number(p.quantity)) ? null : Number(p.quantity),
  }))
}

/** Bind OCR products to a source image; preserve payload order. */
export function mapOcrProductsToRecords(
  image: PurchaseImage,
  products: OcrProductPayload[],
): ProductRecord[] {
  return products.map((p) => {
    const name = sanitizeProductName(p.productName)
    const code = (p.productCode ?? '').trim()
    const total =
      p.totalWeight == null || !Number.isFinite(Number(p.totalWeight))
        ? null
        : Number(p.totalWeight)
    let status = mapStatus(p.status)
    if ((!name || !code || total == null) && status === 'success') {
      status = 'uncertain'
    }
    return {
      id: createId('prod'),
      sourceImageId: image.id,
      sourceImageIndex: image.index,
      productName: name,
      productCode: code,
      totalWeight: total,
      weightUnit: (p.weightUnit && String(p.weightUnit).trim()) || 'kg',
      packages: mapPackages(p),
      status,
    }
  })
}

/** Sort products by image index then stable insertion order within image. */
export function sortProducts(products: ProductRecord[]): ProductRecord[] {
  return [...products].sort((a, b) => {
    if (a.sourceImageIndex !== b.sourceImageIndex) {
      return a.sourceImageIndex - b.sourceImageIndex
    }
    return 0
  })
}

/** After image delete/reindex: drop orphans and refresh sourceImageIndex. */
export function syncProductsAfterImageChange(
  products: ProductRecord[],
  images: PurchaseImage[],
): ProductRecord[] {
  const indexById = new Map(images.map((img) => [img.id, img.index]))
  const kept = products.filter((p) => indexById.has(p.sourceImageId))
  return sortProducts(
    kept.map((p) => ({
      ...p,
      sourceImageIndex: indexById.get(p.sourceImageId) ?? p.sourceImageIndex,
    })),
  )
}

export function emptyPackageLine(): PackageLine {
  return { id: createId('pkg'), weight: null, unit: 'kg', quantity: null }
}

/** Higher = more complete extraction (used to avoid regressions on re-OCR). */
export function productListRichness(products: ProductRecord[]): number {
  let score = products.length * 100
  for (const p of products) {
    if (p.productName.trim()) score += 5
    if (p.productCode.trim()) score += 5
    if (p.totalWeight != null) score += 5
    score += p.packages.length * 10
  }
  return score
}
