import * as vscode from 'vscode';

const TOKEN_KEY = 'bella.jwt';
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
    await this.context.secrets.delete(USER_KEY);
  }

  getConversationId(): string | undefined {
    return this.context.workspaceState.get<string>(CONVERSATION_KEY);
  }

  async setConversationId(conversationId: string | undefined): Promise<void> {
    await this.context.workspaceState.update(CONVERSATION_KEY, conversationId);
  }
}
