/**
 * Lightweight checks for purchase-order WeChat text + weight rules.
 * Run: npx tsx scripts/smoke-purchase-order.mts
 */

function formatWeightValue(n: number | null): string {
  if (n == null || !Number.isFinite(n)) return ''
  const rounded = Math.round(n * 1000) / 1000
  if (Number.isInteger(rounded)) return String(rounded)
  return String(rounded)
}

function formatWeChatText(product: {
  productName: string
  productCode: string
  totalWeight: number
  weightUnit: string
  packages: Array<{ weight: number; unit: string; quantity: number }>
}): string {
  const unit = product.weightUnit || 'kg'
  const total = `${formatWeightValue(product.totalWeight)}${unit}`
  const pkg = product.packages
    .map((line) => `${formatWeightValue(line.weight)}${line.unit}/袋装${line.quantity}袋`)
    .join('，')
  const line1 = `领${product.productName}(${product.productCode})${total},${pkg}`
  const line2 = `入库${product.productName}(${product.productCode})成品数${total}`
  return `${line1}\n${line2}`
}

const dangshen = {
  productName: '党参',
  productCode: 'j26100236',
  totalWeight: 21,
  weightUnit: 'kg',
  packages: [
    { weight: 2.25, unit: 'kg', quantity: 1 },
    { weight: 3, unit: 'kg', quantity: 2 },
    { weight: 6, unit: 'kg', quantity: 2 },
    { weight: 0.75, unit: 'kg', quantity: 1 },
  ],
}

const sum = dangshen.packages.reduce((s, p) => s + p.weight * p.quantity, 0)
const text = formatWeChatText(dangshen)
const expected = [
  '领党参(j26100236)21kg,2.25kg/袋装1袋，3kg/袋装2袋，6kg/袋装2袋，0.75kg/袋装1袋',
  '入库党参(j26100236)成品数21kg',
].join('\n')

if (Math.abs(sum - 21) > 1e-9) {
  console.error('weight sum failed', sum)
  process.exit(1)
}
if (text !== expected) {
  console.error('text mismatch\n', text, '\n', expected)
  process.exit(1)
}

console.log('smoke-purchase-order: ok')
