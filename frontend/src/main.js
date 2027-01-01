import { createApp } from 'vue';
import { createPinia } from 'pinia';
import { createVuetify } from 'vuetify';
import { en, es, pt } from 'vuetify/locale';
import 'vuetify/styles';
import '@mdi/font/css/materialdesignicons.css';
import './style.css';

import App from './App.vue';
import { useAuthStore } from './stores/auth';
import router from './router';
import { i18n } from './i18n';
import { htmlLang } from './i18n/locale';

function initialTheme() {
  const saved = localStorage.getItem('bella-theme');
  if (saved === 'light' || saved === 'dark') {
    return saved;
  }
  if (window.matchMedia && window.matchMedia('(prefers-color-scheme: dark)').matches) {
    return 'dark';
  }
  return 'light';
}

const brandColors = {
  primary: '#FF6B6B',
  'on-primary': '#1A1208',
  secondary: '#A56A2A',
  'on-secondary': '#FFFFFF'
};

const locale = i18n.global.locale;
document.documentElement.lang = htmlLang(locale);

// O locale do Vuetify alinha rótulos internos (limpar, fechar) ao idioma do navegador.
const vuetify = createVuetify({
  locale: {
    locale,
    fallback: 'en',
    messages: { pt, en, es }
  },
  theme: {
    defaultTheme: initialTheme(),
    themes: {
      light: {
        colors: brandColors,
        variables: {
          'medium-emphasis-opacity': 0.78
        }
      },
      dark: {
        colors: {
          ...brandColors,
          secondary: '#E2B070',
          'on-secondary': '#1A1208'
        }
      }
    }
  }
});

// Criar Pinia
const pinia = createPinia();

// Guard de autenticação
router.beforeEach((to, from, next) => {
  const authStore = useAuthStore();

  if (to.name === 'Landing') {
    const access = localStorage.getItem('jwt_token');
    const refresh = localStorage.getItem('refresh_token');
    if (access || refresh || authStore.isAuthenticated) {
      next('/conversations');
      return;
    }
  }
  
  // Verificar se a rota requer autenticação
  if (to.meta.requiresAuth) {
    // Verificar token no localStorage também (pode estar mais atualizado)
    const token = localStorage.getItem('jwt_token');
    const refresh = localStorage.getItem('refresh_token');
    const hasToken = !!(token || refresh);
    
    // Se não há token e store não está autenticado, redirecionar para login
    if (!hasToken && !authStore.isAuthenticated) {
      console.log('Acesso negado: não autenticado, redirecionando para login');
      next('/login');
    } else {
      // Sincronizar store se necessário
      if (token && !authStore.isAuthenticated) {
        authStore.setToken(token);
        const userData = localStorage.getItem('user_data');
        if (userData) {
          try {
            authStore.setUser(JSON.parse(userData));
          } catch (e) {
            console.error('Erro ao parsear user_data:', e);
          }
        }
      }
      next();
    }
  } else {
    // Rota pública, permitir acesso
    next();
  }
});

// Criar e montar aplicação
const app = createApp(App);
app.use(pinia);
app.use(router);
app.use(i18n);
app.use(vuetify);

let firstNavigation = true;
router.afterEach((to) => {
  const key = to.meta.titleKey;
  const page = key ? i18n.global.t(key) : '';
  document.title = page ? `${page} · Bella` : 'Bella';
  if (firstNavigation) {
    firstNavigation = false;
    return;
  }
  const main = document.getElementById('main-content');
  if (main && typeof main.focus === 'function') {
    main.focus();
  }
});

app.mount('#app');

