import { computed, ref } from 'vue'

export type ThemeMode = 'dark' | 'light'

const STORAGE_KEY = 'jasper-theme'

const theme = ref<ThemeMode>('dark')
let initialized = false

function systemTheme(): ThemeMode {
  if (typeof window === 'undefined') return 'dark'
  return window.matchMedia('(prefers-color-scheme: light)').matches ? 'light' : 'dark'
}

function readStored(): ThemeMode | null {
  try {
    const value = localStorage.getItem(STORAGE_KEY)
    if (value === 'light' || value === 'dark') return value
  } catch {
    /* ignore */
  }
  return null
}

function applyTheme(mode: ThemeMode) {
  document.documentElement.dataset.theme = mode
  document.documentElement.style.colorScheme = mode
  theme.value = mode
}

/** Call once before mount to avoid a flash of the wrong theme. */
export function initTheme(): ThemeMode {
  const mode = readStored() ?? systemTheme()
  applyTheme(mode)
  initialized = true
  return mode
}

export function useTheme() {
  if (!initialized && typeof document !== 'undefined') {
    initTheme()
  }

  const isDark = computed(() => theme.value === 'dark')
  const isLight = computed(() => theme.value === 'light')

  function setTheme(mode: ThemeMode) {
    applyTheme(mode)
    try {
      localStorage.setItem(STORAGE_KEY, mode)
    } catch {
      /* ignore */
    }
  }

  function toggleTheme() {
    setTheme(theme.value === 'dark' ? 'light' : 'dark')
  }

  return {
    theme,
    isDark,
    isLight,
    setTheme,
    toggleTheme,
  }
}
