import * as vscode from 'vscode';

export function apiUrl(): string {
  return trimSlash(vscode.workspace.getConfiguration('bella').get<string>('apiUrl') || 'https://bella.orion-services.dev');
}

export function orionUsersUrl(): string {
  return trimSlash(vscode.workspace.getConfiguration('bella').get<string>('orionUsersUrl') || 'https://bella.orion-services.dev/orion-users');
}

function trimSlash(value: string): string {
  return value.replace(/\/+$/, '');
}
