import { platformComingSoon } from '@/config/comingSoon'

export const deskModuleShortcuts = [
  { title: 'Navigation', description: '分类导航与常用链接', to: '/navigation' },
  { title: 'Projects', description: '个人项目与作品', to: '/projects' },
  { title: 'Resources', description: '技术资源', to: '/resources' },
  { title: 'Share', description: '分享推荐', to: '/share' },
  { title: 'Bookmarks', description: '个人书签', to: '/bookmarks' },
  { title: 'Notes', description: '文章与笔记', to: '/notes' },
  { title: 'Tools', description: '时间戳与 JSON 等小工具', to: '/tools' },
  { title: 'About', description: '关于我', to: '/about' },
] as const

/** Desk placeholders — shared copy with Home bottom cards. */
export const deskComingSoon = platformComingSoon.filter(
  (item) =>
    item.titleKey === 'comingSoon.calendarTitle' || item.titleKey === 'comingSoon.captureTitle',
)

export const DESK_RECENT_NOTES_LIMIT = 5

/** Inclusive day count from workStartDate (yyyy-MM-dd) to today (local). */
export function calcWorkDays(workStartDate: string | null | undefined): number | null {
  if (!workStartDate) return null
  const start = parseDateOnly(workStartDate)
  if (!start) return null
  const today = startOfLocalDay(new Date())
  const diffMs = today.getTime() - start.getTime()
  if (diffMs < 0) return 0
  return Math.floor(diffMs / 86_400_000) + 1
}

export function parseDateOnly(value: string): Date | null {
  const match = /^(\d{4})-(\d{2})-(\d{2})$/.exec(value.trim())
  if (!match) return null
  const year = Number(match[1])
  const month = Number(match[2])
  const day = Number(match[3])
  const date = new Date(year, month - 1, day)
  if (date.getFullYear() !== year || date.getMonth() !== month - 1 || date.getDate() !== day) {
    return null
  }
  return date
}

function startOfLocalDay(date: Date): Date {
  return new Date(date.getFullYear(), date.getMonth(), date.getDate())
}

export type CalendarCell = {
  date: Date
  inMonth: boolean
  isToday: boolean
}

export function buildMonthGrid(year: number, monthIndex: number): CalendarCell[] {
  const first = new Date(year, monthIndex, 1)
  const startWeekday = first.getDay() // 0 Sun
  const gridStart = new Date(year, monthIndex, 1 - startWeekday)
  const today = startOfLocalDay(new Date())
  const cells: CalendarCell[] = []
  for (let i = 0; i < 42; i++) {
    const date = new Date(gridStart.getFullYear(), gridStart.getMonth(), gridStart.getDate() + i)
    const dayStart = startOfLocalDay(date)
    cells.push({
      date: dayStart,
      inMonth: dayStart.getMonth() === monthIndex,
      isToday: dayStart.getTime() === today.getTime(),
    })
  }
  return cells
}

export function formatMonthTitle(year: number, monthIndex: number): string {
  return `${year}-${String(monthIndex + 1).padStart(2, '0')}`
}
