import { createApp } from 'vue'
import { createPinia } from 'pinia'

import App from './App.vue'
import router from './router'
import { i18n } from '@/i18n'
import { useAuthStore } from '@/modules/auth/stores/auth'
import { initTheme } from '@/composables/useTheme'
import './assets/main.css'

initTheme()

const app = createApp(App)
const pinia = createPinia()

app.use(pinia)
app.use(router)
app.use(i18n)

const authStore = useAuthStore(pinia)
void authStore.hydrateFromServer()

app.mount('#app')
