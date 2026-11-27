import { createI18n } from 'vue-i18n'
import en from '@/i18n/locales/en'
import zhCN from '@/i18n/locales/zh-CN'

export const LOCALE_STORAGE_KEY = 'jasper-locale'

export type AppLocale = 'zh-CN' | 'en'

export const DEFAULT_LOCALE: AppLocale = 'zh-CN'

export function isAppLocale(value: unknown): value is AppLocale {
  return value === 'zh-CN' || value === 'en'
}

/** Manual preference only — never sniff navigator.language. */
export function readStoredLocale(): AppLocale {
  try {
    const raw = localStorage.getItem(LOCALE_STORAGE_KEY)
    if (isAppLocale(raw)) return raw
  } catch {
    // private mode / blocked storage
  }
  return DEFAULT_LOCALE
}

export function persistLocale(locale: AppLocale) {
  try {
    localStorage.setItem(LOCALE_STORAGE_KEY, locale)
  } catch {
    // ignore
  }
}

export function applyDocumentLang(locale: AppLocale) {
  if (typeof document !== 'undefined') {
    document.documentElement.lang = locale === 'en' ? 'en' : 'zh-CN'
  }
}

const initial = readStoredLocale()
applyDocumentLang(initial)

export const i18n = createI18n({
  legacy: false,
  locale: initial,
  fallbackLocale: DEFAULT_LOCALE,
  messages: {
    'zh-CN': zhCN,
    en,
  },
})

export function setAppLocale(locale: AppLocale) {
  i18n.global.locale.value = locale
  persistLocale(locale)
  applyDocumentLang(locale)
}
