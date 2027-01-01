import { defineStore } from 'pinia';
import { clearSession, hasSession, readStoredUser, saveAuthentication, saveUser } from '../services/session';

export const useAuthStore = defineStore('auth', {
  state: () => ({
    token: localStorage.getItem('jwt_token') || null,
    user: readStoredUser(),
    isAuthenticated: hasSession()
  }),

  actions: {
    setToken(token) {
      this.token = token;
      this.isAuthenticated = Boolean(token);
      if (token) {
        localStorage.setItem('jwt_token', token);
      }
    },

    saveAuthentication(authentication) {
      const user = saveAuthentication(authentication);
      this.token = authentication?.token || null;
      this.isAuthenticated = Boolean(this.token);
      if (user) {
        this.user = user;
      }
      return user;
    },

    setUser(user) {
      this.user = user;
      saveUser(user);
    },

    logout() {
      this.token = null;
      this.user = null;
      this.isAuthenticated = false;
      clearSession();
    }
  }
});
