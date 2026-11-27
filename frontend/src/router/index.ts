import { createRouter, createWebHistory } from 'vue-router'
import HomeView from '@/modules/home/views/HomeView.vue'
import DeskView from '@/modules/desk/views/DeskView.vue'
import NavigationView from '@/modules/navigation/views/NavigationView.vue'
import NavigationAdminView from '@/modules/navigation/views/NavigationAdminView.vue'
import ProjectsView from '@/modules/projects/views/ProjectsView.vue'
import ProjectsAdminView from '@/modules/projects/views/ProjectsAdminView.vue'
import ResourcesView from '@/modules/resources/views/ResourcesView.vue'
import ResourcesAdminView from '@/modules/resources/views/ResourcesAdminView.vue'
import ShareView from '@/modules/share/views/ShareView.vue'
import ShareAdminView from '@/modules/share/views/ShareAdminView.vue'
import BookmarksView from '@/modules/bookmarks/views/BookmarksView.vue'
import BookmarksAdminView from '@/modules/bookmarks/views/BookmarksAdminView.vue'
import NotesView from '@/modules/notes/views/NotesView.vue'
import NotesAdminView from '@/modules/notes/views/NotesAdminView.vue'
import NoteDetailView from '@/modules/notes/views/NoteDetailView.vue'
import AdminHubView from '@/modules/admin/views/AdminHubView.vue'
import AboutView from '@/modules/about/views/AboutView.vue'
import AboutAdminView from '@/modules/about/views/AboutAdminView.vue'
import ToolsView from '@/modules/tools/views/ToolsView.vue'
import TimestampToolView from '@/modules/tools/views/TimestampToolView.vue'
import JsonToolView from '@/modules/tools/views/JsonToolView.vue'
import PositionSizingLabView from '@/modules/tools/views/PositionSizingLabView.vue'
import PurchaseOrderOcrView from '@/modules/tools/views/PurchaseOrderOcrView.vue'
import LoginView from '@/modules/auth/views/LoginView.vue'
import { isAuthenticated } from '@/modules/auth/utils/tokenStorage'

const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  routes: [
    {
      path: '/',
      name: 'home',
      component: HomeView,
      meta: { bare: true },
    },
    {
      path: '/desk',
      name: 'desk',
      component: DeskView,
    },
    {
      path: '/navigation',
      name: 'navigation',
      component: NavigationView,
    },
    {
      path: '/navigation/admin',
      name: 'navigation-admin',
      component: NavigationAdminView,
      meta: { requiresAuth: true },
    },
    {
      path: '/projects',
      name: 'projects',
      component: ProjectsView,
    },
    {
      path: '/projects/admin',
      name: 'projects-admin',
      component: ProjectsAdminView,
      meta: { requiresAuth: true },
    },
    {
      path: '/resources',
      name: 'resources',
      component: ResourcesView,
    },
    {
      path: '/resources/admin',
      name: 'resources-admin',
      component: ResourcesAdminView,
      meta: { requiresAuth: true },
    },
    {
      path: '/share',
      name: 'share',
      component: ShareView,
    },
    {
      path: '/share/admin',
      name: 'share-admin',
      component: ShareAdminView,
      meta: { requiresAuth: true },
    },
    {
      path: '/bookmarks',
      name: 'bookmarks',
      component: BookmarksView,
    },
    {
      path: '/bookmarks/admin',
      name: 'bookmarks-admin',
      component: BookmarksAdminView,
      meta: { requiresAuth: true },
    },
    {
      path: '/notes',
      name: 'notes',
      component: NotesView,
    },
    {
      path: '/notes/admin',
      name: 'notes-admin',
      component: NotesAdminView,
      meta: { requiresAuth: true },
    },
    {
      path: '/notes/:slug',
      name: 'note-detail',
      component: NoteDetailView,
    },
    {
      path: '/admin',
      name: 'admin',
      component: AdminHubView,
      meta: { requiresAuth: true },
    },
    {
      path: '/about',
      name: 'about',
      component: AboutView,
    },
    {
      path: '/about/admin',
      name: 'about-admin',
      component: AboutAdminView,
      meta: { requiresAuth: true },
    },
    {
      path: '/tools',
      name: 'tools',
      component: ToolsView,
    },
    {
      path: '/tools/timestamp',
      name: 'tools-timestamp',
      component: TimestampToolView,
    },
    {
      path: '/tools/json',
      name: 'tools-json',
      component: JsonToolView,
    },
    {
      path: '/tools/position-sizing',
      name: 'tools-position-sizing',
      component: PositionSizingLabView,
    },
    {
      path: '/tools/purchase-order-ocr',
      name: 'tools-purchase-order-ocr',
      component: PurchaseOrderOcrView,
    },
    {
      path: '/login',
      name: 'login',
      component: LoginView,
      meta: { guestOnly: true, hideSidebar: true },
    },
  ],
})

router.beforeEach((to) => {
  const loggedIn = isAuthenticated()

  if (to.meta.requiresAuth && !loggedIn) {
    return {
      name: 'login',
      query: { redirect: to.fullPath },
    }
  }

  if (to.meta.guestOnly && loggedIn && to.name === 'login') {
    return { name: 'home' }
  }

  return true
})

export default router
