import { orionUsersUrl } from './config';
import { t } from './i18n';
import { BellaUser } from './session';
import { userFromAccessToken } from './pkce';

export interface TokenResult {
  token: string;
  refreshToken: string;
  user?: BellaUser;
}

export async function exchangeAuthorizationCode(
  code: string,
  verifier: string,
  redirectUri: string
): Promise<TokenResult> {
  const data = await postForm('/oauth/token', {
    grant_type: 'authorization_code',
    client_id: 'bella-vscode',
    redirect_uri: redirectUri,
    code,
    code_verifier: verifier
  });
  return toTokenResult(data);
}

export async function refreshAccessToken(refreshToken: string): Promise<TokenResult> {
  const data = await postForm('/users/refresh', { refreshToken });
  const token = data?.authentication?.token as string | undefined;
  const nextRefresh = data?.authentication?.refreshToken as string | undefined;
  if (!token || !nextRefresh) {
    throw new Error(t('auth.loginFailed'));
  }
  const rawUser = data?.authentication?.user;
  const user = rawUser
    ? { ...rawUser, id: rawUser.hash || rawUser.email }
    : userFromAccessToken(token);
  return { token, refreshToken: nextRefresh, user };
}

export async function revokeSession(accessToken: string | undefined, refreshToken: string | undefined): Promise<void> {
  if (!accessToken && !refreshToken) {
    return;
  }
  const body = new URLSearchParams();
  if (refreshToken) {
    body.append('refreshToken', refreshToken);
  }
  const headers: Record<string, string> = { 'Content-Type': 'application/x-www-form-urlencoded' };
  if (accessToken) {
    headers.Authorization = `Bearer ${accessToken}`;
  }
  try {
    await fetch(`${orionUsersUrl()}/users/logout`, { method: 'POST', headers, body });
  } catch {
    // Local sign-out still proceeds if Orion Users cannot be reached.
  }
}

export function unvalidatedEmail(user: BellaUser | undefined): boolean {
  return user?.emailValid === false;
}

function toTokenResult(data: any): TokenResult {
  const token = data?.access_token as string | undefined;
  const refreshToken = data?.refresh_token as string | undefined;
  if (!token || !refreshToken) {
    throw new Error(t('auth.loginFailed'));
  }
  return { token, refreshToken, user: userFromAccessToken(token) };
}

async function postForm(path: string, fields: Record<string, string>): Promise<any> {
  const body = new URLSearchParams();
  for (const [key, value] of Object.entries(fields)) {
    body.append(key, value);
  }
  const response = await fetch(`${orionUsersUrl()}${path}`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/x-www-form-urlencoded' },
    body
  });
  const data = await readBody(response);
  if (!response.ok) {
    const message = extractOrionError(data);
    if (response.status === 403 || message === 'Email not validated') {
      throw new Error(t('auth.confirmEmail'));
    }
    if (response.status === 429) {
      throw new Error(t('auth.tooManyAttempts'));
    }
    throw new Error(message || t('auth.loginFailedStatus', response.status));
  }
  return data;
}

async function readBody(response: Response): Promise<any> {
  const text = await response.text();
  if (!text) {
    return {};
  }
  try {
    return JSON.parse(text);
  } catch {
    return { message: text };
  }
}

function extractOrionError(data: any): string | null {
  if (!data) {
    return null;
  }
  if (Array.isArray(data.violations) && data.violations.length > 0) {
    return data.violations.map((item: { message?: string }) => item.message).filter(Boolean).join('; ');
  }
  return data.message || data.title || null;
}
