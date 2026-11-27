import type { PackageLine, ProductRecord } from '@/modules/tools/types/purchaseOrder'
import { sanitizeProductName } from '@/modules/tools/utils/purchaseOrderName'

/** Format weight for WeChat lines: drop useless trailing zeros. */
export function formatWeightValue(n: number | null): string {
  if (n == null || !Number.isFinite(n)) return ''
  const rounded = Math.round(n * 1000) / 1000
  if (Number.isInteger(rounded)) return String(rounded)
  return String(rounded)
}

function formatPackagePart(line: PackageLine): string {
  const w = formatWeightValue(line.weight)
  const u = line.unit || 'kg'
  const q = line.quantity == null ? '' : String(line.quantity)
  return `${w}${u}/袋装${q}袋`
}

/**
 * Two fixed lines per product, in list order. No extra commentary.
 *
 * 领党参(j26100236)21kg,2.25kg/袋装1袋，3kg/袋装2袋
 * 入库党参(j26100236)成品数21kg
 */
export function formatWeChatText(products: ProductRecord[]): string {
  const blocks: string[] = []
  for (const p of products) {
    const name = sanitizeProductName(p.productName)
    const code = p.productCode ?? ''
    const unit = p.weightUnit || 'kg'
    const total = `${formatWeightValue(p.totalWeight)}${unit}`
    const pkg =
      p.packages.length > 0 ? p.packages.map(formatPackagePart).join('，') : ''
    const line1 = pkg
      ? `领${name}(${code})${total},${pkg}`
      : `领${name}(${code})${total}`
    const line2 = `入库${name}(${code})成品数${total}`
    blocks.push(`${line1}\n${line2}`)
  }
  return blocks.join('\n')
}
