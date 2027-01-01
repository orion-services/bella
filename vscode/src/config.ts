import * as vscode from 'vscode';
import { t } from './i18n';

const DEFAULT_API = 'https://bella.orion-services.dev';
const DEFAULT_USERS = 'https://bella.orion-services.dev/orion-users';

export function apiUrl(): string {
  return trimSlash(readUrl('apiUrl', DEFAULT_API));
}

export function orionUsersUrl(): string {
  return trimSlash(readUrl('orionUsersUrl', DEFAULT_USERS));
}

/**
 * Warns when a workspace setting overrides the server URL, and refuses
 * non-local HTTP URLs so credentials are not sent in the clear.
 */
export async function confirmServerUrls(): Promise<boolean> {
  const api = inspectUrl('apiUrl', DEFAULT_API);
  const users = inspectUrl('orionUsersUrl', DEFAULT_USERS);
  if (!api.allowed || !users.allowed) {
    vscode.window.showErrorMessage(t('config.insecureUrl'));
    return false;
  }
  if (api.fromWorkspace || users.fromWorkspace) {
    const choice = await vscode.window.showWarningMessage(
      t('config.workspaceUrl', api.value),
      { modal: true },
      t('config.useWorkspaceUrl')
    );
    return choice === t('config.useWorkspaceUrl');
  }
  return true;
}

function readUrl(key: 'apiUrl' | 'orionUsersUrl', fallback: string): string {
  return inspectUrl(key, fallback).value;
}

function inspectUrl(key: 'apiUrl' | 'orionUsersUrl', fallback: string): {
  value: string;
  fromWorkspace: boolean;
  allowed: boolean;
} {
  const inspected = vscode.workspace.getConfiguration('bella').inspect<string>(key);
  const workspaceValue = inspected?.workspaceValue || inspected?.workspaceFolderValue;
  const value = trimSlash(workspaceValue || inspected?.globalValue || fallback);
  return {
    value,
    fromWorkspace: Boolean(workspaceValue),
    allowed: isAllowedUrl(value)
  };
}

function isAllowedUrl(value: string): boolean {
  try {
    const url = new URL(value);
    if (url.protocol === 'https:') {
      return true;
    }
    return url.protocol === 'http:' && (url.hostname === 'localhost' || url.hostname === '127.0.0.1');
  } catch {
    return false;
  }
}

function trimSlash(value: string): string {
  return value.replace(/\/+$/, '');
}
