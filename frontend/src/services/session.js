import { withoutTwoFactorSecrets } from './twoFactor.js';

const TOKEN_KEY = 'jwt_token';
const REFRESH_KEY = 'refresh_token';
const USER_KEY = 'user_data';
const EXPIRES_KEY = 'token_expires_at';
const REFRESH_SKEW_MS = 60_000;

let refreshInFlight = null;

function usersBaseUrl() {
  const fromEnv = import.meta.env?.VITE_ORION_USERS_URL;
  return fromEnv !== undefined ? fromEnv : 'http://localhost:8082';
}

export function getAccessToken() {
  return localStorage.getItem(TOKEN_KEY);
}

export function getRefreshToken() {
  return localStorage.getItem(REFRESH_KEY);
}

export function hasSession() {
  return Boolean(getAccessToken() || getRefreshToken());
}

export function readStoredUser() {
  const raw = localStorage.getItem(USER_KEY);
  if (!raw) {
    return null;
  }
  try {
    return JSON.parse(raw);
  } catch {
    return null;
  }
}

export function saveUser(user) {
  if (user) {
    localStorage.setItem(USER_KEY, JSON.stringify(withoutTwoFactorSecrets(user)));
  }
}

/**
 * Stores the access token, the rotating refresh token, and the access expiry.
 * Orion Users 0.0.9 issues a 15-minute access token.
 *
 * @param {object | null | undefined} authentication Orion Users authentication payload
 * @returns {object | null} the stored user, with `id` set from the hash
 */
export function saveAuthentication(authentication) {
  const token = authentication?.token;
  if (!token) {
    return null;
  }
  localStorage.setItem(TOKEN_KEY, token);
  if (authentication.refreshToken) {
    localStorage.setItem(REFRESH_KEY, authentication.refreshToken);
  }
  const expiresAt = expiryFromAuthentication(authentication, token);
  if (expiresAt) {
    localStorage.setItem(EXPIRES_KEY, String(expiresAt));
  } else {
    localStorage.removeItem(EXPIRES_KEY);
  }
  const user = authentication.user
    ? {
        ...withoutTwoFactorSecrets(authentication.user),
        id: authentication.user.hash || authentication.user.email
      }
    : null;
  if (user) {
    saveUser(user);
  }
  return user;
}

export function clearSession() {
  localStorage.removeItem(TOKEN_KEY);
  localStorage.removeItem(REFRESH_KEY);
  localStorage.removeItem(USER_KEY);
  localStorage.removeItem(EXPIRES_KEY);
}

export function accessTokenExpiresAt() {
  const stored = Number(localStorage.getItem(EXPIRES_KEY));
  if (Number.isFinite(stored) && stored > 0) {
    return stored;
  }
  return expiryFromJwt(getAccessToken());
}

export function accessTokenNeedsRefresh(now = Date.now()) {
  const token = getAccessToken();
  const refresh = getRefreshToken();
  if (!refresh) {
    return false;
  }
  if (!token) {
    return true;
  }
  const expiresAt = accessTokenExpiresAt();
  if (!expiresAt) {
    return false;
  }
  return expiresAt - now <= REFRESH_SKEW_MS;
}

/**
 * Returns a usable access token, refreshing it when it is about to expire.
 *
 * @returns {Promise<string | null>}
 */
export async function ensureFreshToken() {
  if (accessTokenNeedsRefresh()) {
    const refreshed = await refreshSession();
    if (!refreshed) {
      return null;
    }
  }
  return getAccessToken();
}

/**
 * Exchanges the refresh token for a new access token. Concurrent callers share one request.
 *
 * @returns {Promise<boolean>} true when a new access token was stored
 */
export function refreshSession() {
  if (!refreshInFlight) {
    refreshInFlight = rotateRefreshToken().finally(() => {
      refreshInFlight = null;
    });
  }
  return refreshInFlight;
}

/**
 * Revokes the refresh session on Orion Users and clears the local copy.
 */
export async function revokeSession() {
  const refreshToken = getRefreshToken();
  const accessToken = getAccessToken();
  clearSession();
  if (!refreshToken && !accessToken) {
    return;
  }
  const body = new URLSearchParams();
  if (refreshToken) {
    body.append('refreshToken', refreshToken);
  }
  const headers = { 'Content-Type': 'application/x-www-form-urlencoded' };
  if (accessToken) {
    headers.Authorization = `Bearer ${accessToken}`;
  }
  try {
    await fetch(`${usersBaseUrl()}/users/logout`, {
      method: 'POST',
      headers,
      body
    });
  } catch {
    // The local session is already cleared. A failed revoke still signs the browser out.
  }
}

async function rotateRefreshToken() {
  const refreshToken = getRefreshToken();
  if (!refreshToken) {
    return false;
  }
  const body = new URLSearchParams();
  body.append('refreshToken', refreshToken);
  try {
    const response = await fetch(`${usersBaseUrl()}/users/refresh`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/x-www-form-urlencoded' },
      body
    });
    if (!response.ok) {
      clearSession();
      return false;
    }
    const data = await response.json();
    return Boolean(saveAuthentication(data?.authentication));
  } catch {
    return false;
  }
}

function expiryFromAuthentication(authentication, token) {
  const expiresIn = Number(authentication?.expiresIn);
  if (Number.isFinite(expiresIn) && expiresIn > 0) {
    return Date.now() + expiresIn * 1000;
  }
  return expiryFromJwt(token);
}

export function expiryFromJwt(token) {
  if (!token || token.split('.').length < 2) {
    return null;
  }
  try {
    const payload = token.split('.')[1].replace(/-/g, '+').replace(/_/g, '/');
    const padded = payload + '='.repeat((4 - (payload.length % 4)) % 4);
    const claims = JSON.parse(atob(padded));
    const exp = Number(claims?.exp);
    return Number.isFinite(exp) && exp > 0 ? exp * 1000 : null;
  } catch {
    return null;
  }
}
