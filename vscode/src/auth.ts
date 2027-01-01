import * as vscode from 'vscode';
import { t } from './i18n';
import { exchangeAuthorizationCode, refreshAccessToken, revokeSession, unvalidatedEmail } from './orionUsers';
import { createOAuthState, createPkcePair } from './pkce';
import { orionUsersUrl } from './config';
import { SessionStore } from './session';

const REDIRECT_URI = 'vscode://orion-services.bella-vscode/callback';
const LOGIN_TIMEOUT_MS = 5 * 60 * 1000;

let pendingLogin: {
  state: string;
  resolve: (code: string) => void;
  reject: (error: Error) => void;
} | undefined;

export function registerAuthCallback(context: vscode.ExtensionContext): void {
  context.subscriptions.push(
    vscode.window.registerUriHandler({
      handleUri(uri: vscode.Uri) {
        completeBrowserLogin(uri);
      }
    })
  );
}

export async function loginWithBrowser(session: SessionStore): Promise<boolean> {
  try {
    const { verifier, challenge } = createPkcePair();
    const state = createOAuthState();
    const code = await waitForAuthorizationCode(state, challenge);
    const result = await exchangeAuthorizationCode(code, verifier, REDIRECT_URI);
    if (unvalidatedEmail(result.user)) {
      throw new Error(t('auth.confirmEmail'));
    }
    await session.setToken(result.token);
    await session.setRefreshToken(result.refreshToken);
    if (result.user) {
      await session.setUser(result.user);
    }
    await vscode.commands.executeCommand('setContext', 'bella.loggedIn', true);
    vscode.window.showInformationMessage(
      result.user?.email ? t('auth.sessionStartedAs', result.user.email) : t('auth.sessionStarted')
    );
    return true;
  } catch (error) {
    const message = error instanceof Error ? error.message : t('auth.loginFailure');
    vscode.window.showErrorMessage(`Bella: ${message}`);
    return false;
  }
}

export async function refreshSession(session: SessionStore): Promise<boolean> {
  const refreshToken = await session.getRefreshToken();
  if (!refreshToken) {
    return false;
  }
  try {
    const result = await refreshAccessToken(refreshToken);
    await session.setToken(result.token);
    await session.setRefreshToken(result.refreshToken);
    if (result.user) {
      await session.setUser(result.user);
    }
    return true;
  } catch {
    await session.clear();
    return false;
  }
}

export async function freshAccessToken(session: SessionStore): Promise<string | undefined> {
  if (await session.accessTokenNeedsRefresh()) {
    const refreshed = await refreshSession(session);
    if (!refreshed) {
      return undefined;
    }
  }
  return session.getToken();
}

export async function logout(session: SessionStore): Promise<void> {
  const accessToken = await session.getToken();
  const refreshToken = await session.getRefreshToken();
  await revokeSession(accessToken, refreshToken);
  await session.clear();
  await session.setConversationId(undefined);
  await vscode.commands.executeCommand('setContext', 'bella.loggedIn', false);
}

function waitForAuthorizationCode(state: string, challenge: string): Promise<string> {
  if (pendingLogin) {
    pendingLogin.reject(new Error(t('auth.loginCancelled')));
    pendingLogin = undefined;
  }
  const authorize = new URL(`${orionUsersUrl().replace(/\/$/, '')}/oauth/authorize`);
  authorize.searchParams.set('response_type', 'code');
  authorize.searchParams.set('client_id', 'bella-vscode');
  authorize.searchParams.set('redirect_uri', REDIRECT_URI);
  authorize.searchParams.set('code_challenge', challenge);
  authorize.searchParams.set('code_challenge_method', 'S256');
  authorize.searchParams.set('state', state);

  return new Promise<string>((resolve, reject) => {
    const timer = setTimeout(() => {
      if (pendingLogin?.state === state) {
        pendingLogin = undefined;
        reject(new Error(t('auth.loginTimedOut')));
      }
    }, LOGIN_TIMEOUT_MS);
    pendingLogin = {
      state,
      resolve: (code: string) => {
        clearTimeout(timer);
        resolve(code);
      },
      reject: (error: Error) => {
        clearTimeout(timer);
        reject(error);
      }
    };
    vscode.env.openExternal(vscode.Uri.parse(authorize.toString())).then(
      (opened) => {
        if (!opened && pendingLogin?.state === state) {
          pendingLogin = undefined;
          clearTimeout(timer);
          reject(new Error(t('auth.browserFailed')));
        }
      },
      () => {
        if (pendingLogin?.state === state) {
          pendingLogin = undefined;
          clearTimeout(timer);
          reject(new Error(t('auth.browserFailed')));
        }
      }
    );
  });
}

function completeBrowserLogin(uri: vscode.Uri): void {
  if (!pendingLogin) {
    return;
  }
  const params = new URLSearchParams(uri.query);
  const error = params.get('error');
  const state = params.get('state');
  const code = params.get('code');
  const current = pendingLogin;
  pendingLogin = undefined;
  if (error || !code || state !== current.state) {
    current.reject(new Error(t('auth.loginFailed')));
    return;
  }
  current.resolve(code);
}
