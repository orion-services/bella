import * as vscode from 'vscode';
import { login, loginWith2FA, unvalidatedEmail } from './orionUsers';
import { SessionStore } from './session';

export async function loginWithDialogs(session: SessionStore): Promise<boolean> {
  const email = await vscode.window.showInputBox({
    title: 'Bella: Entrar',
    prompt: 'E-mail',
    ignoreFocusOut: true,
    validateInput: (value) => (value.includes('@') ? undefined : 'Informe um e-mail válido.')
  });
  if (!email) {
    return false;
  }

  const password = await vscode.window.showInputBox({
    title: 'Bella: Entrar',
    prompt: 'Senha',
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
        title: 'Bella: verificação em duas etapas',
        prompt: 'Código de 6 dígitos',
        ignoreFocusOut: true,
        validateInput: (value) => (/^\d{6}$/.test(value) ? undefined : 'Informe o código de 6 dígitos.')
      });
      if (!code) {
        return false;
      }
      result = await loginWith2FA(email.trim(), code);
    }
    if (!result.token || !result.user) {
      throw new Error('Não foi possível entrar. Verifique e-mail e senha.');
    }
    if (unvalidatedEmail(result.user)) {
      throw new Error('Confirme o e-mail da conta antes de entrar.');
    }
    await session.setToken(result.token);
    await session.setUser(result.user);
    await vscode.commands.executeCommand('setContext', 'bella.loggedIn', true);
    vscode.window.showInformationMessage(`Bella: sessão iniciada${result.user.email ? ` (${result.user.email})` : ''}.`);
    return true;
  } catch (error) {
    const message = error instanceof Error ? error.message : 'Falha no login.';
    vscode.window.showErrorMessage(`Bella: ${message}`);
    return false;
  }
}

export async function logout(session: SessionStore): Promise<void> {
  await session.clear();
  await session.setConversationId(undefined);
  await vscode.commands.executeCommand('setContext', 'bella.loggedIn', false);
}
