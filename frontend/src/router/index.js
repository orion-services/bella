import { createRouter, createWebHistory } from 'vue-router';
import Landing from '../components/Landing.vue';
import Login from '../components/Login.vue';
import Register from '../components/Register.vue';
import RecoverPassword from '../components/RecoverPassword.vue';
import ConfirmEmail from '../components/ConfirmEmail.vue';
import Settings from '../components/Settings.vue';
import TwoFactorSettings from '../components/TwoFactorSettings.vue';
import ChatInterface from '../components/ChatInterface.vue';
import ConversationList from '../components/ConversationList.vue';
import NotFound from '../components/NotFound.vue';

const routes = [
  {
    path: '/',
    name: 'Landing',
    component: Landing,
    meta: { titleKey: 'titles.landing' }
  },
  {
    path: '/register',
    name: 'Register',
    component: Register,
    meta: { titleKey: 'titles.register' }
  },
  {
    path: '/login',
    name: 'Login',
    component: Login,
    meta: { titleKey: 'titles.login' }
  },
  {
    path: '/recover-password',
    name: 'RecoverPassword',
    component: RecoverPassword,
    meta: { titleKey: 'titles.recover' }
  },
  {
    path: '/confirm-email',
    name: 'ConfirmEmail',
    component: ConfirmEmail,
    meta: { titleKey: 'titles.confirmEmail' }
  },
  {
    path: '/settings',
    name: 'Settings',
    component: Settings,
    meta: { requiresAuth: true, titleKey: 'titles.settings' }
  },
  {
    path: '/settings/2fa',
    name: 'TwoFactorSettings',
    component: TwoFactorSettings,
    meta: { requiresAuth: true, titleKey: 'titles.twoFactor' }
  },
  {
    path: '/chat/:conversationId?',
    name: 'Chat',
    component: ChatInterface,
    meta: { requiresAuth: true, titleKey: 'titles.chat' }
  },
  {
    path: '/conversations',
    name: 'Conversations',
    component: ConversationList,
    meta: { requiresAuth: true, titleKey: 'titles.conversations' }
  },
  {
    path: '/:pathMatch(.*)*',
    name: 'NotFound',
    component: NotFound,
    meta: { titleKey: 'titles.notFound' }
  }
];

const router = createRouter({
  history: createWebHistory(),
  routes
});

export default router;

