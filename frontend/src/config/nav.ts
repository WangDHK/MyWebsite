export type AppNavItem = {
  /** i18n key under `nav.*` */
  labelKey: string
  to: string
  /** Match strategy for sidebar active state */
  match?: 'exact' | 'prefix'
}

/** Sidebar: shipped modules only (doc 11 §2.2). Labels via vue-i18n. */
export const sidebarNav: AppNavItem[] = [
  { labelKey: 'nav.home', to: '/', match: 'exact' },
  { labelKey: 'nav.desk', to: '/desk', match: 'exact' },
  { labelKey: 'nav.navigation', to: '/navigation', match: 'prefix' },
  { labelKey: 'nav.projects', to: '/projects', match: 'prefix' },
  { labelKey: 'nav.resources', to: '/resources', match: 'prefix' },
  { labelKey: 'nav.share', to: '/share', match: 'prefix' },
  { labelKey: 'nav.bookmarks', to: '/bookmarks', match: 'prefix' },
  { labelKey: 'nav.notes', to: '/notes', match: 'prefix' },
  { labelKey: 'nav.tools', to: '/tools', match: 'prefix' },
  { labelKey: 'nav.about', to: '/about', match: 'prefix' },
]

/** Featured routes for the glass landing top nav / chips. */
export const landingFeaturedLinks: AppNavItem[] = [
  { labelKey: 'nav.desk', to: '/desk' },
  { labelKey: 'nav.navigation', to: '/navigation' },
  { labelKey: 'nav.projects', to: '/projects' },
  { labelKey: 'nav.notes', to: '/notes' },
  { labelKey: 'nav.tools', to: '/tools' },
  { labelKey: 'nav.about', to: '/about' },
]

export function isNavActive(path: string, item: AppNavItem): boolean {
  if (item.match === 'exact' || item.to === '/') {
    return path === item.to
  }
  return path === item.to || path.startsWith(`${item.to}/`)
}
