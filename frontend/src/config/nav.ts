export type AppNavItem = {
  label: string
  to: string
  /** Match strategy for sidebar active state */
  match?: 'exact' | 'prefix'
}

/** Sidebar: shipped modules only (doc 11 §2.2). */
export const sidebarNav: AppNavItem[] = [
  { label: 'Home', to: '/', match: 'exact' },
  { label: 'Desk', to: '/desk', match: 'exact' },
  { label: 'Navigation', to: '/navigation', match: 'prefix' },
  { label: 'Projects', to: '/projects', match: 'prefix' },
  { label: 'Resources', to: '/resources', match: 'prefix' },
  { label: 'Share', to: '/share', match: 'prefix' },
  { label: 'Bookmarks', to: '/bookmarks', match: 'prefix' },
  { label: 'Notes', to: '/notes', match: 'prefix' },
  { label: 'Tools', to: '/tools', match: 'prefix' },
  { label: 'About', to: '/about', match: 'prefix' },
]

/** Compact “featured” text links on the public landing page (doc 11 Q3). */
export const landingFeaturedLinks: AppNavItem[] = [
  { label: 'Navigation', to: '/navigation' },
  { label: 'Projects', to: '/projects' },
  { label: 'Bookmarks', to: '/bookmarks' },
  { label: 'Notes', to: '/notes' },
  { label: 'About', to: '/about' },
]

export function isNavActive(path: string, item: AppNavItem): boolean {
  if (item.match === 'exact' || item.to === '/') {
    return path === item.to
  }
  return path === item.to || path.startsWith(`${item.to}/`)
}
