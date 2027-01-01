import {
  clearSession,
  getAccessToken,
  hasSession,
  readStoredUser,
  revokeSession,
  saveAuthentication,
  saveUser
} from './session';

export const authService = {
  setToken(token) {
    if (token) {
      localStorage.setItem('jwt_token', token);
    }
  },

  getToken() {
    return getAccessToken();
  },

  saveAuthentication(authentication) {
    return saveAuthentication(authentication);
  },

  removeToken() {
    clearSession();
  },

  isAuthenticated() {
    return hasSession();
  },

  setUser(user) {
    saveUser(user);
  },

  getUser() {
    return readStoredUser();
  },

  async logout() {
    await revokeSession();
  }
};
