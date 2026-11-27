import type { PackageLine, ProductRecord, WeightCheckResult } from '@/modules/tools/types/purchaseOrder'

const EPS = 1e-6

/** Σ(weight × quantity); null if any line is incomplete. */
export function sumPackageWeight(packages: PackageLine[]): number | null {
  if (!packages.length) return 0
  let sum = 0
  for (const line of packages) {
    if (line.weight == null || line.quantity == null) return null
    if (!Number.isFinite(line.weight) || !Number.isFinite(line.quantity)) return null
    sum += line.weight * line.quantity
  }
  return round3(sum)
}

export function checkProductWeight(product: ProductRecord): WeightCheckResult {
  const packageSum = sumPackageWeight(product.packages)
  const totalWeight = product.totalWeight
  const unit = product.weightUnit || 'kg'

  if (packageSum == null || totalWeight == null || !Number.isFinite(totalWeight)) {
    return {
      packageSum,
      totalWeight,
      unit,
      ok: null,
      message: '重量信息不完整，无法自动校验',
    }
  }

  const ok = Math.abs(packageSum - totalWeight) <= EPS
  return {
    packageSum,
    totalWeight,
    unit,
    ok,
    message: ok
      ? null
      : `包装合计 ${formatNum(packageSum)}${unit} ≠ 总重量 ${formatNum(totalWeight)}${unit}`,
  }
}

function round3(n: number): number {
  return Math.round(n * 1000) / 1000
}

function formatNum(n: number): string {
  return Number.isInteger(n) ? String(n) : String(round3(n))
}
