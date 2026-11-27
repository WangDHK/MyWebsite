<script setup lang="ts">
import { computed, onMounted, onUnmounted, ref } from 'vue'
import { RouterLink } from 'vue-router'
import { useI18n } from 'vue-i18n'
import ThemeToggle from '@/components/app/ThemeToggle.vue'
import LocaleToggle from '@/components/app/LocaleToggle.vue'
import { useAuthStore } from '@/modules/auth/stores/auth'
import { platformComingSoon } from '@/config/comingSoon'
import { fetchAbout } from '@/modules/about/services/aboutService'
import { fetchProjects } from '@/modules/projects/services/projectService'
import type { AboutProfile } from '@/modules/about/types/about'
import type { ProjectItem } from '@/modules/projects/types/project'

const { t, locale } = useI18n()
const authStore = useAuthStore()
const avatarTo = computed(() => (authStore.isLoggedIn ? '/admin' : '/login'))
const avatarLabel = computed(() =>
  authStore.isLoggedIn ? t('home.adminHub') : t('home.login'),
)

const FALLBACK_BRAND = 'Jasper'

const menuOpen = ref(false)
const now = ref(new Date())
const profile = ref<AboutProfile | null>(null)
const projects = ref<ProjectItem[]>([])
let timer: ReturnType<typeof setInterval> | undefined

/** Top nav: curated subset of shipped modules (full list remains in AppShell sidebar). */
const navItems = [
  { labelKey: 'nav.home', to: '/' },
  { labelKey: 'nav.desk', to: '/desk' },
  { labelKey: 'nav.navigation', to: '/navigation' },
  { labelKey: 'nav.projects', to: '/projects' },
  { labelKey: 'nav.notes', to: '/notes' },
  { labelKey: 'nav.tools', to: '/tools' },
  { labelKey: 'nav.about', to: '/about' },
] as const

/** High-frequency only — full module list stays in top nav / AppShell sidebar. */
const quickLinks = [
  { labelKey: 'nav.desk', to: '/desk' },
  { labelKey: 'nav.projects', to: '/projects' },
  { labelKey: 'nav.notes', to: '/notes' },
] as const

/** Bottom row: placeholders (not module nav) — filled later with spotlight / previews. */
const featureCards = platformComingSoon

const brandName = computed(() => profile.value?.displayName?.trim() || FALLBACK_BRAND)

const heroTitle = computed(() => {
  const name = profile.value?.displayName?.trim()
  if (!name) return `${t('home.fallbackTitleLine1')}\n${t('home.fallbackTitleLine2')}`
  return name
})

const heroSub = computed(() => {
  const headline = profile.value?.headline?.trim()
  if (headline) return headline
  return t('home.fallbackSub')
})

const avatarLetter = computed(() => brandName.value.charAt(0).toUpperCase() || 'J')

const activeProjects = computed(() => {
  if (projects.value.length === 0) {
    return [
      { name: t('home.fallbackProject1'), status: t('home.inProgress') },
      { name: t('home.fallbackProject2'), status: t('home.inProgress') },
      { name: t('home.fallbackProject3'), status: t('home.inProgress') },
    ]
  }
  return projects.value.slice(0, 3).map((p) => ({
    name: p.title,
    status: t('home.inProgress'),
  }))
})

const clockLocale = computed(() => (locale.value === 'en' ? 'en-US' : 'zh-CN'))

const clockLabel = computed(() => {
  const d = now.value
  const tag = clockLocale.value
  const date = d.toLocaleDateString(tag, {
    weekday: 'short',
    year: 'numeric',
    month: '2-digit',
    day: '2-digit',
  })
  const time = d.toLocaleTimeString(tag, {
    hour: '2-digit',
    minute: '2-digit',
    second: '2-digit',
    hour12: false,
  })
  return { date, time }
})

onMounted(() => {
  timer = setInterval(() => {
    now.value = new Date()
  }, 1000)

  void Promise.all([
    fetchAbout()
      .then((data) => {
        profile.value = data
      })
      .catch(() => {
        profile.value = null
      }),
    fetchProjects()
      .then((data) => {
        projects.value = data
      })
      .catch(() => {
        projects.value = []
      }),
  ])
})

onUnmounted(() => {
  if (timer) clearInterval(timer)
})

function closeMenu() {
  menuOpen.value = false
}
</script>

<template>
  <div class="glass-home">
    <div class="glass-home__bg" aria-hidden="true" />
    <div class="glass-home__stars" aria-hidden="true" />
    <div class="glass-home__veil" aria-hidden="true" />

    <header class="glass-nav">
      <RouterLink to="/" class="glass-nav__logo" @click="closeMenu">{{ brandName }}</RouterLink>

      <button
        type="button"
        class="glass-nav__burger"
        :aria-expanded="menuOpen"
        :aria-label="t('home.openMenu')"
        @click="menuOpen = !menuOpen"
      >
        <span />
        <span />
        <span />
      </button>

      <nav class="glass-nav__menu" :class="{ 'is-open': menuOpen }">
        <RouterLink
          v-for="item in navItems"
          :key="item.to"
          :to="item.to"
          class="glass-nav__link"
          @click="closeMenu"
        >
          {{ t(item.labelKey) }}
        </RouterLink>
      </nav>

      <div class="glass-nav__actions">
        <LocaleToggle />
        <ThemeToggle button-class="glass-icon-btn" />
        <RouterLink :to="avatarTo" class="glass-avatar" :aria-label="avatarLabel">
          <span>{{ avatarLetter }}</span>
        </RouterLink>
      </div>
    </header>

    <main class="glass-main">
      <section class="glass-hero">
        <p class="glass-hero__kicker">{{ t('home.kicker') }}</p>
        <h1 class="glass-hero__title">
          <template v-if="profile?.displayName?.trim()">{{ heroTitle }}</template>
          <template v-else
            >{{ t('home.fallbackTitleLine1') }}<br />{{ t('home.fallbackTitleLine2') }}</template
          >
        </h1>
        <p class="glass-hero__sub">{{ heroSub }}</p>
        <RouterLink to="/desk" class="glass-cta">{{ t('home.enterDesk') }}</RouterLink>
      </section>

      <aside class="glass-panel" :aria-label="t('home.sidePanel')">
        <div class="glass-panel__block">
          <p class="glass-panel__label">{{ t('home.liveTime') }}</p>
          <p class="glass-panel__time">{{ clockLabel.time }}</p>
          <p class="glass-panel__date">{{ clockLabel.date }}</p>
        </div>

        <div class="glass-panel__block">
          <p class="glass-panel__label">{{ t('home.inProgress') }}</p>
          <ul class="glass-panel__list">
            <li v-for="item in activeProjects" :key="item.name">
              <span>{{ item.name }}</span>
              <em>{{ item.status }}</em>
            </li>
          </ul>
        </div>

        <div class="glass-panel__block">
          <p class="glass-panel__label">{{ t('home.quickEntry') }}</p>
          <div class="glass-panel__chips">
            <RouterLink v-for="link in quickLinks" :key="link.to" :to="link.to" class="glass-chip">
              {{ t(link.labelKey) }}
            </RouterLink>
          </div>
        </div>

        <blockquote class="glass-quote">
          <p>“{{ t('home.quote') }}”</p>
          <cite>— {{ t('shell.brand') }}</cite>
        </blockquote>
      </aside>
    </main>

    <section class="glass-cards" :aria-label="t('home.comingSection')">
      <article
        v-for="card in featureCards"
        :key="card.titleKey"
        class="glass-card glass-card--placeholder"
        :data-tone="card.tone"
      >
        <div class="glass-card__thumb" aria-hidden="true" />
        <div class="glass-card__body">
          <div class="glass-card__text">
            <p class="glass-card__soon">{{ t('home.comingSoon') }}</p>
            <h2>{{ t(card.titleKey) }}</h2>
            <p>{{ t(card.descriptionKey) }}</p>
          </div>
          <span class="glass-card__arrow" aria-hidden="true">···</span>
        </div>
      </article>
    </section>

    <div class="glass-scroll-hint" aria-hidden="true">
      <span>Scroll</span>
      <i />
    </div>
  </div>
</template>

<style scoped>
.glass-home {
  --glass-bg: var(--glass-panel-bg);
  --glass-border: var(--color-border);
  --glass-text: var(--color-fg);
  --glass-muted: var(--color-fg-muted);
  --glass-accent: var(--color-accent);

  position: relative;
  min-height: 100vh;
  color: var(--glass-text);
  font-family: var(--font-body);
  overflow-x: hidden;
  scroll-behavior: smooth;
}

.glass-home__bg {
  position: fixed;
  inset: 0;
  z-index: 0;
  background-color: var(--atmosphere-base);
  background-image:
    linear-gradient(180deg, var(--atmosphere-overlay-top), var(--atmosphere-overlay-bottom)),
    radial-gradient(ellipse 50% 40% at 20% 30%, var(--atmosphere-veil-a), transparent 60%),
    radial-gradient(ellipse 40% 35% at 85% 20%, var(--atmosphere-veil-b), transparent 55%),
    url('/home-bg.svg');
  background-size: cover;
  background-position: center;
}

.glass-home__stars {
  position: fixed;
  inset: 0;
  z-index: 1;
  pointer-events: none;
  background-image:
    radial-gradient(1px 1px at 12% 18%, rgba(255, 255, 255, 0.7), transparent),
    radial-gradient(1.5px 1.5px at 28% 42%, rgba(196, 181, 253, 0.55), transparent),
    radial-gradient(1px 1px at 63% 22%, rgba(255, 255, 255, 0.55), transparent),
    radial-gradient(1.5px 1.5px at 81% 58%, rgba(196, 181, 253, 0.45), transparent),
    radial-gradient(1px 1px at 44% 76%, rgba(255, 255, 255, 0.4), transparent);
  opacity: var(--star-opacity);
  animation: glass-twinkle 8s ease-in-out infinite alternate;
}

.glass-home__veil {
  display: none;
}

.glass-nav,
.glass-main,
.glass-cards,
.glass-scroll-hint {
  position: relative;
  z-index: 2;
}

.glass-nav {
  position: relative;
  display: grid;
  grid-template-columns: auto 1fr auto;
  align-items: center;
  gap: 1rem;
  padding: 1.1rem 1.5rem;
  max-width: 1200px;
  margin: 0 auto;
}

.glass-nav__logo {
  font-family: var(--font-display);
  font-size: 1.25rem;
  font-weight: 600;
  letter-spacing: 0.04em;
  color: var(--glass-text);
  text-decoration: none;
  text-shadow: 0 1px 12px rgba(0, 0, 0, 0.45);
}

.glass-nav__menu {
  display: flex;
  justify-content: center;
  gap: 1.35rem;
}

.glass-nav__link {
  color: var(--glass-muted);
  text-decoration: none;
  font-size: 0.9rem;
  letter-spacing: 0.02em;
  text-shadow: 0 1px 8px rgba(0, 0, 0, 0.4);
  transition: color 0.25s ease;
}

.glass-nav__link:hover,
.glass-nav__link.router-link-active {
  color: var(--glass-text);
}

.glass-nav__actions {
  display: flex;
  align-items: center;
  gap: 0.55rem;
}

.glass-icon-btn,
.glass-avatar {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 2.25rem;
  height: 2.25rem;
  border-radius: 999px;
  border: 1px solid var(--glass-border);
  background: var(--glass-bg);
  backdrop-filter: var(--glass-blur);
  -webkit-backdrop-filter: var(--glass-blur);
  color: var(--glass-text);
  cursor: pointer;
  transition:
    transform 0.25s ease,
    background 0.25s ease,
    border-color 0.25s ease;
  text-decoration: none;
}

.glass-icon-btn:hover,
.glass-avatar:hover {
  transform: translateY(-1px);
  background: rgba(255, 255, 255, 0.1);
  border-color: rgba(255, 255, 255, 0.28);
}

.glass-avatar span {
  font-size: 0.8rem;
  font-weight: 600;
}

.glass-nav__burger {
  display: none;
  flex-direction: column;
  justify-content: center;
  gap: 5px;
  width: 2.25rem;
  height: 2.25rem;
  padding: 0;
  border: 1px solid var(--glass-border);
  border-radius: 0.6rem;
  background: var(--glass-bg);
  backdrop-filter: var(--glass-blur);
  -webkit-backdrop-filter: var(--glass-blur);
  cursor: pointer;
}

.glass-nav__burger span {
  display: block;
  width: 14px;
  height: 1.5px;
  margin: 0 auto;
  background: var(--glass-text);
}

.glass-main {
  display: grid;
  grid-template-columns: minmax(0, 1.35fr) minmax(260px, 320px);
  gap: 2rem;
  align-items: start;
  max-width: 1200px;
  margin: 0 auto;
  padding: 2.5rem 1.5rem 1.5rem;
  min-height: calc(100vh - 14rem);
}

.glass-hero {
  padding-top: 2rem;
  max-width: 36rem;
}

.glass-hero__kicker {
  margin: 0 0 1rem;
  font-size: 0.75rem;
  letter-spacing: 0.18em;
  text-transform: uppercase;
  color: var(--glass-accent);
  text-shadow: 0 1px 10px rgba(0, 0, 0, 0.4);
}

.glass-hero__title {
  margin: 0;
  font-family: var(--font-display);
  font-size: clamp(2.2rem, 5vw, 3.4rem);
  font-weight: 600;
  line-height: 1.15;
  letter-spacing: -0.02em;
  text-shadow: 0 2px 24px rgba(0, 0, 0, 0.55);
}

.glass-hero__sub {
  margin: 1.25rem 0 2rem;
  font-size: 1.05rem;
  line-height: 1.65;
  color: var(--glass-muted);
  text-shadow: 0 1px 12px rgba(0, 0, 0, 0.45);
}

.glass-cta {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  padding: 0.85rem 1.6rem;
  border-radius: 999px;
  border: 1px solid rgba(196, 181, 253, 0.45);
  background: linear-gradient(135deg, rgba(124, 92, 255, 0.85), rgba(99, 102, 241, 0.75));
  color: #fff;
  font-weight: 600;
  text-decoration: none;
  box-shadow: 0 10px 30px rgba(76, 29, 149, 0.35);
  transition:
    transform 0.3s ease,
    box-shadow 0.3s ease,
    filter 0.3s ease;
}

.glass-cta:hover {
  transform: translateY(-3px) scale(1.02);
  box-shadow: 0 16px 36px rgba(124, 92, 255, 0.45);
  filter: brightness(1.08);
}

.glass-panel {
  position: sticky;
  top: 1.25rem;
  display: flex;
  flex-direction: column;
  gap: 1.15rem;
  padding: 1.25rem;
  border-radius: 1.15rem;
  border: 1px solid var(--glass-border);
  background: var(--glass-bg);
  backdrop-filter: var(--glass-blur);
  -webkit-backdrop-filter: var(--glass-blur);
  box-shadow: 0 20px 50px rgba(0, 0, 0, 0.28);
}

.glass-panel__label {
  margin: 0 0 0.55rem;
  font-size: 0.7rem;
  letter-spacing: 0.14em;
  text-transform: uppercase;
  color: var(--glass-accent);
}

.glass-panel__time {
  margin: 0;
  font-family: var(--font-display);
  font-size: 1.85rem;
  font-weight: 600;
  letter-spacing: 0.04em;
  text-shadow: 0 1px 12px rgba(0, 0, 0, 0.4);
}

.glass-panel__date {
  margin: 0.25rem 0 0;
  font-size: 0.85rem;
  color: var(--glass-muted);
}

.glass-panel__list {
  margin: 0;
  padding: 0;
  list-style: none;
  display: flex;
  flex-direction: column;
  gap: 0.55rem;
}

.glass-panel__list li {
  display: flex;
  justify-content: space-between;
  gap: 0.75rem;
  font-size: 0.9rem;
  padding-bottom: 0.45rem;
  border-bottom: 1px solid rgba(255, 255, 255, 0.08);
}

.glass-panel__list em {
  font-style: normal;
  font-size: 0.75rem;
  color: var(--glass-accent);
  white-space: nowrap;
}

.glass-panel__chips {
  display: flex;
  flex-wrap: wrap;
  gap: 0.45rem;
}

.glass-chip {
  padding: 0.35rem 0.7rem;
  border-radius: 999px;
  border: 1px solid rgba(255, 255, 255, 0.12);
  background: rgba(255, 255, 255, 0.06);
  color: var(--glass-muted);
  font-size: 0.78rem;
  text-decoration: none;
  transition:
    background 0.25s ease,
    color 0.25s ease,
    border-color 0.25s ease;
}

.glass-chip:hover {
  color: var(--glass-text);
  background: rgba(196, 181, 253, 0.16);
  border-color: rgba(196, 181, 253, 0.35);
}

.glass-quote {
  margin: 0;
  padding-top: 0.35rem;
  border-top: 1px solid rgba(255, 255, 255, 0.1);
}

.glass-quote p {
  margin: 0.75rem 0 0.4rem;
  font-size: 0.92rem;
  line-height: 1.55;
  color: var(--glass-text);
  text-shadow: 0 1px 10px rgba(0, 0, 0, 0.35);
}

.glass-quote cite {
  font-style: normal;
  font-size: 0.75rem;
  color: var(--glass-muted);
}

.glass-cards {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 0.85rem;
  max-width: 1200px;
  margin: 0 auto;
  padding: 0 1.5rem 3.5rem;
}

.glass-card {
  display: flex;
  flex-direction: column;
  overflow: hidden;
  border-radius: 1rem;
  border: 1px solid var(--glass-border);
  background: var(--glass-bg);
  backdrop-filter: var(--glass-blur);
  -webkit-backdrop-filter: var(--glass-blur);
  text-decoration: none;
  color: inherit;
  transition:
    transform 0.3s ease,
    box-shadow 0.3s ease,
    border-color 0.3s ease,
    background 0.3s ease;
}

.glass-card--placeholder {
  border-style: dashed;
  opacity: 0.92;
  cursor: default;
}

.glass-card--placeholder:hover {
  transform: none;
  box-shadow: var(--glass-shadow);
}

.glass-card:not(.glass-card--placeholder):hover {
  transform: translateY(-6px);
  border-color: rgba(255, 255, 255, 0.28);
  background: rgba(255, 255, 255, 0.1);
  box-shadow: 0 18px 40px rgba(0, 0, 0, 0.35);
}

.glass-card__soon {
  margin: 0 0 0.35rem;
  font-size: 0.65rem;
  letter-spacing: 0.14em;
  text-transform: uppercase;
  color: var(--glass-accent);
}

.glass-card__thumb {
  height: 72px;
  background:
    linear-gradient(135deg, rgba(255, 255, 255, 0.12), transparent 55%),
    radial-gradient(circle at 30% 40%, rgba(196, 181, 253, 0.45), transparent 55%),
    linear-gradient(160deg, #1e1635, #0d0a18);
}

.glass-card[data-tone='indigo'] .glass-card__thumb {
  background:
    linear-gradient(135deg, rgba(255, 255, 255, 0.1), transparent 55%),
    radial-gradient(circle at 70% 30%, rgba(129, 140, 248, 0.5), transparent 55%),
    linear-gradient(160deg, #171a36, #0c0d18);
}

.glass-card[data-tone='fuchsia'] .glass-card__thumb {
  background:
    linear-gradient(135deg, rgba(255, 255, 255, 0.1), transparent 55%),
    radial-gradient(circle at 40% 60%, rgba(232, 121, 249, 0.4), transparent 55%),
    linear-gradient(160deg, #2a1530, #100812);
}

.glass-card[data-tone='sky'] .glass-card__thumb {
  background:
    linear-gradient(135deg, rgba(255, 255, 255, 0.1), transparent 55%),
    radial-gradient(circle at 60% 40%, rgba(125, 211, 252, 0.4), transparent 55%),
    linear-gradient(160deg, #122033, #0a1018);
}

.glass-card[data-tone='rose'] .glass-card__thumb {
  background:
    linear-gradient(135deg, rgba(255, 255, 255, 0.1), transparent 55%),
    radial-gradient(circle at 35% 45%, rgba(251, 113, 133, 0.4), transparent 55%),
    linear-gradient(160deg, #2a1420, #12080e);
}

.glass-card__body {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 0.5rem;
  padding: 0.85rem 0.9rem 1rem;
}

.glass-card__text h2 {
  margin: 0;
  font-family: var(--font-display);
  font-size: 0.95rem;
  font-weight: 600;
  text-shadow: 0 1px 8px rgba(0, 0, 0, 0.35);
}

.glass-card__text p {
  margin: 0.3rem 0 0;
  font-size: 0.72rem;
  line-height: 1.4;
  color: var(--glass-muted);
}

.glass-card__arrow {
  flex-shrink: 0;
  font-size: 1rem;
  color: var(--glass-accent);
  transition: transform 0.3s ease;
}

.glass-card:hover .glass-card__arrow {
  transform: translateX(3px);
}

.glass-scroll-hint {
  position: fixed;
  left: 1.25rem;
  bottom: 1.25rem;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 0.45rem;
  color: var(--glass-muted);
  font-size: 0.65rem;
  letter-spacing: 0.16em;
  text-transform: uppercase;
  pointer-events: none;
}

.glass-scroll-hint i {
  display: block;
  width: 1px;
  height: 28px;
  background: linear-gradient(to bottom, rgba(255, 255, 255, 0.55), transparent);
  animation: glass-scroll-line 1.8s ease-in-out infinite;
}

@keyframes glass-twinkle {
  from {
    opacity: 0.55;
  }
  to {
    opacity: 1;
  }
}

@keyframes glass-scroll-line {
  0%,
  100% {
    opacity: 0.35;
    transform: scaleY(0.7);
  }
  50% {
    opacity: 1;
    transform: scaleY(1);
  }
}

@media (max-width: 960px) {
  .glass-main {
    grid-template-columns: 1fr;
    min-height: auto;
    padding-top: 1.5rem;
  }

  .glass-panel {
    display: none;
  }

  .glass-cards {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .glass-scroll-hint {
    display: none;
  }
}

@media (max-width: 720px) {
  .glass-nav {
    grid-template-columns: auto auto 1fr;
  }

  .glass-nav__burger {
    display: inline-flex;
    order: 2;
  }

  .glass-nav__actions {
    justify-self: end;
    order: 3;
  }

  .glass-nav__menu {
    position: absolute;
    top: 4.1rem;
    left: 1rem;
    right: 1rem;
    z-index: 5;
    display: none;
    flex-direction: column;
    gap: 0.35rem;
    padding: 0.85rem;
    border-radius: 1rem;
    border: 1px solid var(--glass-border);
    background: var(--glass-menu-bg);
    backdrop-filter: var(--glass-blur);
    -webkit-backdrop-filter: var(--glass-blur);
  }

  .glass-nav__menu.is-open {
    display: flex;
  }

  .glass-nav__link {
    padding: 0.65rem 0.75rem;
    border-radius: 0.55rem;
  }

  .glass-nav__link:hover {
    background: rgba(255, 255, 255, 0.06);
  }

  .glass-cards {
    grid-template-columns: 1fr;
    padding-bottom: 2rem;
  }

  .glass-hero {
    padding-top: 1rem;
  }
}
</style>
