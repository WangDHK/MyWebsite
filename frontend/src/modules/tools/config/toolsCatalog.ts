export type ToolEntry = {
  id: string
  title: string
  description: string
  to: string
}

/** Frontend-only utility catalog (no backend). */
export const toolsCatalog: ToolEntry[] = [
  {
    id: 'timestamp',
    title: 'Timestamp',
    description: 'Unix 秒 / 毫秒与本地时间互转。',
    to: '/tools/timestamp',
  },
  {
    id: 'json',
    title: 'JSON formatter',
    description: '格式化、压缩并校验 JSON。',
    to: '/tools/json',
  },
]
