import * as vscode from 'vscode';

export function apiUrl(): string {
  return trimSlash(vscode.workspace.getConfiguration('bella').get<string>('apiUrl') || 'http://localhost:8080');
}

export function orionUsersUrl(): string {
  return trimSlash(vscode.workspace.getConfiguration('bella').get<string>('orionUsersUrl') || 'http://localhost:8082');
}

function trimSlash(value: string): string {
  return value.replace(/\/+$/, '');
}
