import * as vscode from 'vscode';
import { t } from './i18n';
import { login, loginWith2FA, unvalidatedEmail } from './orionUsers';
import { SessionStore } from './session';

export async function loginWithDialogs(session: SessionStore): Promise<boolean> {
  const email = await vscode.window.showInputBox({
    title: t('auth.loginTitle'),
    prompt: t('auth.email'),
    ignoreFocusOut: true,
    validateInput: (value) => (value.includes('@') ? undefined : t('auth.invalidEmail'))
  });
  if (!email) {
    return false;
  }

  const password = await vscode.window.showInputBox({
    title: t('auth.loginTitle'),
    prompt: t('auth.password'),
    password: true,
    ignoreFocusOut: true
  });
  if (!password) {
    return false;
  }

  try {
    let result = await login(email.trim(), password);
    if (result.requires2FA) {
      const code = await vscode.window.showInputBox({
        title: t('auth.twoFactorTitle'),
        prompt: t('auth.twoFactorCode'),
        ignoreFocusOut: true,
        validateInput: (value) => (/^\d{6}$/.test(value) ? undefined : t('auth.invalidCode'))
      });
      if (!code) {
        return false;
      }
      result = await loginWith2FA(email.trim(), code);
    }
    if (!result.token || !result.user) {
      throw new Error(t('auth.loginFailed'));
    }
    if (unvalidatedEmail(result.user)) {
      throw new Error(t('auth.confirmEmail'));
    }
    await session.setToken(result.token);
    await session.setUser(result.user);
    await vscode.commands.executeCommand('setContext', 'bella.loggedIn', true);
    vscode.window.showInformationMessage(
      result.user.email ? t('auth.sessionStartedAs', result.user.email) : t('auth.sessionStarted')
    );
    return true;
  } catch (error) {
    const message = error instanceof Error ? error.message : t('auth.loginFailure');
    vscode.window.showErrorMessage(`Bella: ${message}`);
    return false;
  }
}

export async function logout(session: SessionStore): Promise<void> {
  await session.clear();
  await session.setConversationId(undefined);
  await vscode.commands.executeCommand('setContext', 'bella.loggedIn', false);
}
