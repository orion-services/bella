import * as vscode from 'vscode';
import { t } from './i18n';
import { resolveServerUrl } from './serverUrl';

const DEFAULT_API = 'https://bella.orion-services.dev';
const DEFAULT_USERS = 'https://bella.orion-services.dev/orion-users';

export function apiUrl(): string {
  return readUrl('apiUrl', DEFAULT_API).value;
}

export function orionUsersUrl(): string {
  return readUrl('orionUsersUrl', DEFAULT_USERS).value;
}

/**
 * Refuses a user URL that is not HTTPS, except localhost.
 * A workspace setting cannot change the server: it is ignored and the student is told.
 */
export async function confirmServerUrls(): Promise<boolean> {
  const api = readUrl('apiUrl', DEFAULT_API);
  const users = readUrl('orionUsersUrl', DEFAULT_USERS);
  if (!api.allowed || !users.allowed) {
    vscode.window.showErrorMessage(t('config.insecureUrl'));
    return false;
  }
  const ignored = api.ignoredWorkspaceUrl || users.ignoredWorkspaceUrl;
  if (ignored) {
    await vscode.window.showWarningMessage(t('config.workspaceUrlIgnored', ignored), { modal: true });
  }
  return true;
}

function readUrl(key: 'apiUrl' | 'orionUsersUrl', fallback: string) {
  const inspected = vscode.workspace.getConfiguration('bella').inspect<string>(key);
  return resolveServerUrl(inspected, fallback);
}
