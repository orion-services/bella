import { createRouter, createWebHistory } from 'vue-router';
import Login from '../components/Login.vue';
import Register from '../components/Register.vue';
import RecoverPassword from '../components/RecoverPassword.vue';
import ConfirmEmail from '../components/ConfirmEmail.vue';
import Settings from '../components/Settings.vue';
import TwoFactorSettings from '../components/TwoFactorSettings.vue';
import ChatInterface from '../components/ChatInterface.vue';
import ConversationList from '../components/ConversationList.vue';

const routes = [
  {
    path: '/',
    redirect: '/conversations'
  },
  {
    path: '/register',
    name: 'Register',
    component: Register
  },
  {
    path: '/login',
    name: 'Login',
    component: Login
  },
  {
    path: '/recover-password',
    name: 'RecoverPassword',
    component: RecoverPassword
  },
  {
    path: '/confirm-email',
    name: 'ConfirmEmail',
    component: ConfirmEmail
  },
  {
    path: '/settings',
    name: 'Settings',
    component: Settings,
    meta: { requiresAuth: true }
  },
  {
    path: '/settings/2fa',
    name: 'TwoFactorSettings',
    component: TwoFactorSettings,
    meta: { requiresAuth: true }
  },
  {
    path: '/chat/:conversationId?',
    name: 'Chat',
    component: ChatInterface,
    meta: { requiresAuth: true }
  },
  {
    path: '/conversations',
    name: 'Conversations',
    component: ConversationList,
    meta: { requiresAuth: true }
  }
];

const router = createRouter({
  history: createWebHistory(),
  routes
});

export default router;

