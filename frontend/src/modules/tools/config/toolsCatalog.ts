export type ToolEntry = {
  id: string
  titleKey: string
  descriptionKey: string
  to: string
}

/** Tools catalog — all tools are public (no login). Copy via vue-i18n. */
export const toolsCatalog: ToolEntry[] = [
  {
    id: 'timestamp',
    titleKey: 'toolsCatalog.timestampTitle',
    descriptionKey: 'toolsCatalog.timestampDesc',
    to: '/tools/timestamp',
  },
  {
    id: 'json',
    titleKey: 'toolsCatalog.jsonTitle',
    descriptionKey: 'toolsCatalog.jsonDesc',
    to: '/tools/json',
  },
  {
    id: 'position-sizing',
    titleKey: 'toolsCatalog.positionTitle',
    descriptionKey: 'toolsCatalog.positionDesc',
    to: '/tools/position-sizing',
  },
  {
    id: 'purchase-order-ocr',
    titleKey: 'toolsCatalog.ocrTitle',
    descriptionKey: 'toolsCatalog.ocrDesc',
    to: '/tools/purchase-order-ocr',
  },
]
