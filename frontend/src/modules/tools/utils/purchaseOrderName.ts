/**
 * Strip ticket noise commonly glued onto herb names by OCR, e.g.
 * "党参 1kg/袋 中药饮片" → "党参".
 */
export function sanitizeProductName(name: string | null | undefined): string {
  if (!name) return ''
  let s = name.trim()
  // Packaging specs: 1kg/袋、2.25 kg / 袋、500g/袋装 …
  s = s.replace(/\d+(?:\.\d+)?\s*(?:kg|g|KG|G)\s*\/\s*袋(?:装)?/gi, ' ')
  s = s.replace(/中药饮片/g, ' ')
  s = s.replace(/饮片/g, ' ')
  s = s.replace(/[，,、/|]+/g, ' ')
  s = s.replace(/\s+/g, ' ').trim()
  return s
}
