import { apiUrl } from './config';
import { HttpError, UnauthorizedError } from './errors';
import { t } from './i18n';
import { readSse } from './sse';

export interface ChatMessage {
  type?: string | { name?: string };
  message?: string;
  content?: string;
  copied?: boolean;
  liked?: boolean;
}

export interface MemoryResponse {
  conversationId?: string;
  messages?: ChatMessage[];
}

export interface Conversation {
  id: string;
  title?: string;
  startedAt?: string;
}

export class BellaApi {
  constructor(
    private readonly getToken: () => Promise<string | undefined>,
    private readonly refreshSession: () => Promise<boolean>
  ) {}

  async listConversations(userId: string): Promise<Conversation[]> {
    const data = await this.json(`/bella/users/${encodeURIComponent(userId)}/conversations`);
    return Array.isArray(data) ? data as Conversation[] : [];
  }

  async createConversation(userId: string, title: string): Promise<Conversation> {
    const data = await this.json(`/bella/users/${encodeURIComponent(userId)}/conversations`, {
      method: 'POST',
      body: JSON.stringify({ title })
    });
    if (!data?.id) {
      throw new Error(t('error.noConversationId'));
    }
    return data as Conversation;
  }

  async getMemory(userId: string, conversationId: string): Promise<MemoryResponse | null> {
    try {
      return await this.json(
        `/bella/memory?userId=${encodeURIComponent(userId)}&conversationId=${encodeURIComponent(conversationId)}`
      );
    } catch (error) {
      if (error instanceof HttpError && error.status === 404) {
        return null;
      }
      throw error;
    }
  }

  async streamChat(
    conversationId: string,
    prompt: string,
    workspaceContext: string | undefined,
    activeFile: string | undefined,
    onMessage: (chunk: string) => void
  ): Promise<void> {
    const token = await this.requireToken();
    const body: Record<string, string> = { conversationId, prompt, source: 'VSCODE' };
    if (workspaceContext) {
      body.workspaceContext = workspaceContext;
    }
    if (activeFile) {
      body.activeFile = activeFile;
    }
    let response = await fetch(`${apiUrl()}/bella/chatbot`, {
      method: 'POST',
      headers: {
        Authorization: `Bearer ${token}`,
        'Content-Type': 'application/json',
        Accept: 'text/event-stream'
      },
      body: JSON.stringify(body)
    });
    if (response.status === 401 && (await this.refreshSession())) {
      const renewed = await this.requireToken();
      response = await fetch(`${apiUrl()}/bella/chatbot`, {
        method: 'POST',
        headers: {
          Authorization: `Bearer ${renewed}`,
          'Content-Type': 'application/json',
          Accept: 'text/event-stream'
        },
        body: JSON.stringify(body)
      });
    }
    await this.ensureOk(response);
    await readSse(response, onMessage);
  }

  async markMessageCopied(conversationId: string, sequence: number): Promise<void> {
    await this.json(
      `/bella/conversations/${encodeURIComponent(conversationId)}/messages/${sequence}/copied`,
      { method: 'PATCH' }
    );
  }

  async markMessageLiked(conversationId: string, sequence: number): Promise<void> {
    await this.json(
      `/bella/conversations/${encodeURIComponent(conversationId)}/messages/${sequence}/liked`,
      { method: 'PATCH' }
    );
  }

  private async json(path: string, init: RequestInit = {}): Promise<any> {
    const token = await this.requireToken();
    let response = await fetch(`${apiUrl()}${path}`, {
      ...init,
      headers: {
        Authorization: `Bearer ${token}`,
        'Content-Type': 'application/json',
        ...(init.headers || {})
      }
    });
    if (response.status === 401 && (await this.refreshSession())) {
      const renewed = await this.requireToken();
      response = await fetch(`${apiUrl()}${path}`, {
        ...init,
        headers: {
          Authorization: `Bearer ${renewed}`,
          'Content-Type': 'application/json',
          ...(init.headers || {})
        }
      });
    }
    await this.ensureOk(response);
    if (response.status === 204) {
      return null;
    }
    const text = await response.text();
    return text ? JSON.parse(text) : null;
  }

  private async requireToken(): Promise<string> {
    const token = await this.getToken();
    if (!token) {
      throw new UnauthorizedError(t('error.loginRequired'));
    }
    return token;
  }

  private async ensureOk(response: Response): Promise<void> {
    if (response.status === 401) {
      throw new UnauthorizedError();
    }
    if (response.ok) {
      return;
    }
    let message = t('error.http', response.status);
    const text = await response.text();
    if (text) {
      try {
        const data = JSON.parse(text);
        message = data?.message || data?.error || text;
      } catch {
        message = text;
      }
    }
    throw new HttpError(response.status, message);
  }
}

export function messageText(message: ChatMessage): string {
  return String(message.message ?? message.content ?? '');
}

export function isUserMessage(message: ChatMessage): boolean {
  const raw = message.type;
  const value = typeof raw === 'object' && raw?.name ? raw.name : raw;
  const normalized = String(value || '').toUpperCase();
  return normalized === 'USER' || normalized === 'HUMAN';
}
