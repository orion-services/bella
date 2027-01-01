import * as vscode from 'vscode';
import { accessTokenExpiresAt } from './pkce';

const TOKEN_KEY = 'bella.jwt';
const REFRESH_KEY = 'bella.refresh';
const USER_KEY = 'bella.user';
const CONVERSATION_KEY = 'bella.conversationId';

export interface BellaUser {
  id: string;
  hash?: string;
  email?: string;
  name?: string;
  emailValid?: boolean;
}

export class SessionStore {
  constructor(private readonly context: vscode.ExtensionContext) {}

  async getToken(): Promise<string | undefined> {
    return this.context.secrets.get(TOKEN_KEY);
  }

  async setToken(token: string): Promise<void> {
    await this.context.secrets.store(TOKEN_KEY, token);
  }

  async getRefreshToken(): Promise<string | undefined> {
    return this.context.secrets.get(REFRESH_KEY);
  }

  async setRefreshToken(token: string): Promise<void> {
    await this.context.secrets.store(REFRESH_KEY, token);
  }

  async hasSession(): Promise<boolean> {
    return Boolean((await this.getToken()) || (await this.getRefreshToken()));
  }

  async accessTokenNeedsRefresh(): Promise<boolean> {
    const refresh = await this.getRefreshToken();
    if (!refresh) {
      return false;
    }
    const token = await this.getToken();
    if (!token) {
      return true;
    }
    const expiresAt = accessTokenExpiresAt(token);
    if (!expiresAt) {
      return false;
    }
    return expiresAt - Date.now() <= 60_000;
  }

  async getUser(): Promise<BellaUser | undefined> {
    const raw = await this.context.secrets.get(USER_KEY);
    if (!raw) {
      return undefined;
    }
    try {
      return JSON.parse(raw) as BellaUser;
    } catch {
      return undefined;
    }
  }

  async setUser(user: BellaUser): Promise<void> {
    await this.context.secrets.store(USER_KEY, JSON.stringify(user));
  }

  async clear(): Promise<void> {
    await this.context.secrets.delete(TOKEN_KEY);
    await this.context.secrets.delete(REFRESH_KEY);
    await this.context.secrets.delete(USER_KEY);
  }

  getConversationId(): string | undefined {
    return this.context.workspaceState.get<string>(CONVERSATION_KEY);
  }

  async setConversationId(conversationId: string | undefined): Promise<void> {
    await this.context.workspaceState.update(CONVERSATION_KEY, conversationId);
  }
}
