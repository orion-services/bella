<template>
  <v-app>
    <a class="skip-link" href="#main-content">{{ $t('app.skipToContent') }}</a>
    <v-app-bar color="primary" class="app-bar">
      <v-app-bar-title>
        <router-link to="/" class="app-bar-brand" :aria-label="$t('app.home')">
          <img :src="appIcon" alt="" class="app-bar-logo" />
          <span class="app-bar-name">Orion Bella</span>
        </router-link>
      </v-app-bar-title>
      <v-spacer></v-spacer>
      <v-menu>
        <template #activator="{ props }">
          <v-btn
            v-bind="props"
            variant="text"
            class="locale-btn"
            :aria-label="$t('app.language')"
          >
            {{ localeLabel }}
          </v-btn>
        </template>
        <v-list density="compact">
          <v-list-item
            v-for="option in localeOptions"
            :key="option.code"
            :active="option.code === $i18n.locale"
            @click="chooseLocale(option.code)"
          >
            <v-list-item-title>{{ option.label }}</v-list-item-title>
          </v-list-item>
        </v-list>
      </v-menu>
      <v-btn
        icon
        :aria-label="isDark ? $t('app.useLightTheme') : $t('app.useDarkTheme')"
        @click="toggleTheme"
      >
        <v-icon aria-hidden="true">{{ isDark ? 'mdi-weather-sunny' : 'mdi-weather-night' }}</v-icon>
      </v-btn>
      <v-btn
        v-if="!isAuthenticated && $route.path !== '/register'"
        to="/register"
        icon
        :aria-label="$t('app.register')"
      >
        <v-icon aria-hidden="true">mdi-account-plus</v-icon>
      </v-btn>
      <v-btn
        v-if="!isAuthenticated && $route.path !== '/login'"
        to="/login"
        icon
        :aria-label="$t('app.signIn')"
      >
        <v-icon aria-hidden="true">mdi-login</v-icon>
      </v-btn>
      <v-btn v-if="isAuthenticated" to="/conversations" icon :aria-label="$t('app.conversations')">
        <v-icon aria-hidden="true">mdi-message</v-icon>
      </v-btn>
      <v-btn v-if="isAuthenticated" to="/settings" icon :aria-label="$t('app.settings')">
        <v-icon aria-hidden="true">mdi-cog</v-icon>
      </v-btn>
      <v-btn v-if="isAuthenticated" icon :aria-label="$t('app.logout')" @click="logout">
        <v-icon aria-hidden="true">mdi-logout</v-icon>
      </v-btn>
    </v-app-bar>
    <v-main id="main-content" class="fill-height" tabindex="-1" style="height: calc(100vh - 64px); overflow: auto;">
      <router-view style="height: 100%;"></router-view>
    </v-main>
  </v-app>
</template>

<script>
import { useTheme } from 'vuetify';
import { useAuthStore } from './stores/auth';
import { authService } from './services/auth';
import { setLocale } from './i18n';
import { htmlLang } from './i18n/locale';
import appIcon from './assets/icon2.png';

export default {
  name: 'App',
  setup() {
    const theme = useTheme();
    return { theme, appIcon };
  },
  computed: {
    isAuthenticated() {
      const authStore = useAuthStore();
      return authStore.isAuthenticated;
    },
    isDark() {
      return this.theme.global.current.value.dark;
    },
    localeLabel() {
      return String(this.$i18n.locale || 'en').toUpperCase();
    },
    localeOptions() {
      return [
        { code: 'pt', label: 'Português' },
        { code: 'en', label: 'English' },
        { code: 'es', label: 'Español' }
      ];
    }
  },
  methods: {
    toggleTheme() {
      const next = this.isDark ? 'light' : 'dark';
      this.theme.global.name.value = next;
      localStorage.setItem('bella-theme', next);
    },
    chooseLocale(next) {
      setLocale(next);
      document.documentElement.lang = htmlLang(next);
      if (this.$vuetify?.locale) {
        this.$vuetify.locale.current = next;
      }
      const key = this.$route.meta.titleKey;
      const page = key ? this.$t(key) : '';
      document.title = page ? `${page} · Bella` : 'Bella';
    },
    async logout() {
      const authStore = useAuthStore();
      await authService.logout();
      authStore.logout();
      this.$router.push('/login');
    }
  }
};
</script>

<style scoped>
.app-bar-brand {
  display: inline-flex;
  align-items: center;
  gap: 0.75rem;
  color: inherit;
  text-decoration: none;
  min-width: 0;
}

.app-bar-logo {
  height: 40px;
  width: auto;
  display: block;
  flex-shrink: 0;
}

.app-bar-name {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.locale-btn {
  min-width: 2.5rem;
  font-weight: 600;
}

.app-bar :deep(.v-toolbar-title) {
  flex: 1 1 auto;
  min-width: 0;
  max-width: none;
  overflow: visible;
}

@media (max-width: 600px) {
  .app-bar-logo {
    height: 32px;
  }

  .app-bar-name {
    font-size: 0.95rem;
  }

  .app-bar :deep(.v-btn--icon) {
    width: 36px;
    height: 36px;
  }
}
</style>
