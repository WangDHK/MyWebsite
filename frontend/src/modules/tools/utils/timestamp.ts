export type TimestampUnit = 'seconds' | 'milliseconds'

export function nowAs(unit: TimestampUnit): number {
  const ms = Date.now()
  return unit === 'seconds' ? Math.floor(ms / 1000) : ms
}

export function parseTimestampInput(raw: string): number | null {
  const trimmed = raw.trim()
  if (!trimmed) return null
  if (!/^-?\d+$/.test(trimmed)) return null
  const value = Number(trimmed)
  if (!Number.isSafeInteger(value)) return null
  return value
}

export function timestampToDate(value: number, unit: TimestampUnit): Date | null {
  const ms = unit === 'seconds' ? value * 1000 : value
  const date = new Date(ms)
  if (Number.isNaN(date.getTime())) return null
  return date
}

export function dateToTimestamp(date: Date, unit: TimestampUnit): number {
  const ms = date.getTime()
  return unit === 'seconds' ? Math.floor(ms / 1000) : ms
}

export function parseLocalDateTimeInput(raw: string): Date | null {
  const trimmed = raw.trim()
  if (!trimmed) return null
  // datetime-local: YYYY-MM-DDTHH:mm or with seconds
  const date = new Date(trimmed)
  if (Number.isNaN(date.getTime())) return null
  return date
}

export function toDatetimeLocalValue(date: Date): string {
  const pad = (n: number) => String(n).padStart(2, '0')
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}T${pad(date.getHours())}:${pad(date.getMinutes())}:${pad(date.getSeconds())}`
}

export function formatLocale(date: Date): string {
  return date.toLocaleString(undefined, {
    year: 'numeric',
    month: '2-digit',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit',
    second: '2-digit',
    hour12: false,
  })
}
