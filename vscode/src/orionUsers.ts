import { orionUsersUrl } from './config';
import { t } from './i18n';
import { BellaUser } from './session';

export interface LoginResult {
  token?: string;
  user?: BellaUser;
  requires2FA: boolean;
}

export async function login(email: string, password: string): Promise<LoginResult> {
  const data = await postForm('/users/login', { email, password });
  return toLoginResult(data);
}

export async function loginWith2FA(email: string, code: string): Promise<LoginResult> {
  const data = await postForm('/users/login/2fa', { email, code });
  return toLoginResult(data);
}

export function unvalidatedEmail(user: BellaUser | undefined): boolean {
  return user?.emailValid === false;
}

function toLoginResult(data: any): LoginResult {
  if (data?.requires2FA) {
    return { requires2FA: true };
  }
  const token = data?.authentication?.token as string | undefined;
  const rawUser = data?.authentication?.user;
  const user = rawUser
    ? {
        ...rawUser,
        id: rawUser.hash || rawUser.email
      }
    : undefined;
  return { token, user, requires2FA: false };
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
