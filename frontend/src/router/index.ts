import { createRouter, createWebHistory } from 'vue-router'
import HomeView from '@/modules/home/views/HomeView.vue'
import NavigationView from '@/modules/navigation/views/NavigationView.vue'
import NavigationAdminView from '@/modules/navigation/views/NavigationAdminView.vue'

const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  routes: [
    {
      path: '/',
      name: 'home',
      component: HomeView,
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
    },
  ],
})

export default router
