import * as crypto from 'crypto';
import * as vscode from 'vscode';
import { chatStrings, uiLocale } from './i18n';
import { ChatAttachment } from './selection';

export interface ChatItem {
  role: 'user' | 'assistant';
  text: string;
  sequence?: number;
  copied?: boolean;
  liked?: boolean;
}

export interface ConversationItem {
  id: string;
  title?: string;
  startedAt?: string;
}

export type ChatViewMessage = {
  type: string;
  text?: string;
  id?: string;
  sequence?: number;
  kind?: string;
};

export class ChatViewProvider implements vscode.WebviewViewProvider {
  static readonly viewId = 'bella.chat';

  private view?: vscode.WebviewView;
  private messages: ChatItem[] = [];
  private conversations: ConversationItem[] = [];
  private activeConversationId?: string;
  private viewMode: 'chat' | 'list' = 'chat';
  private loggedIn = false;
  private busy = false;
  private attachments: ChatAttachment[] = [];

  constructor(private readonly extensionUri: vscode.Uri) {}

  resolveWebviewView(view: vscode.WebviewView): void {
    this.view = view;
    view.webview.options = {
      enableScripts: true,
      localResourceRoots: [vscode.Uri.joinPath(this.extensionUri, 'media')]
    };
    view.webview.html = this.html(view.webview);
    view.webview.onDidReceiveMessage((message) => {
      this.onMessage?.(message);
    });
    this.postState();
  }

  onMessage?: (message: ChatViewMessage) => void;

  setLoggedIn(loggedIn: boolean): void {
    this.loggedIn = loggedIn;
    if (!loggedIn) {
      this.conversations = [];
      this.activeConversationId = undefined;
      this.viewMode = 'chat';
      this.messages = [];
      this.attachments = [];
    }
    this.postState();
  }

  setConversations(conversations: ConversationItem[]): void {
    this.conversations = conversations;
    this.postState();
  }

  setActiveConversation(conversationId: string | undefined): void {
    this.activeConversationId = conversationId;
    this.postState();
  }

  setViewMode(viewMode: 'chat' | 'list'): void {
    this.viewMode = viewMode;
    this.postState();
  }

  setMessages(messages: ChatItem[]): void {
    this.messages = messages;
    this.postState();
  }

  addMessage(item: ChatItem): void {
    this.messages = [...this.messages, item];
    this.postState();
  }

  updateLast(text: string): void {
    if (this.messages.length === 0) {
      return;
    }
    const last = this.messages[this.messages.length - 1];
    this.messages = [...this.messages.slice(0, -1), { ...last, text }];
    this.postState();
  }

  setBusy(busy: boolean): void {
    this.busy = busy;
    this.postState();
  }

  attachmentsSnapshot(): ChatAttachment[] {
    return [...this.attachments];
  }

  hasProjectAttachment(): boolean {
    return this.attachments.some((item) => item.kind === 'project');
  }

  upsertAttachment(attachment: ChatAttachment): boolean {
    const attachingProject = attachment.kind === 'project';
    const hasProject = this.attachments.some((item) => item.kind === 'project');
    const hasSelection = this.attachments.some((item) => item.kind !== 'project');
    if ((attachingProject && hasSelection) || (!attachingProject && hasProject)) {
      return false;
    }
    this.attachments = [
      ...this.attachments.filter((item) => item.kind !== attachment.kind),
      attachment
    ];
    this.postState();
    return true;
  }

  removeAttachment(kind: string): void {
    this.attachments = this.attachments.filter((item) => item.kind !== kind);
    this.postState();
  }

  clearAttachments(): void {
    this.attachments = [];
    this.postState();
  }

  messageCount(): number {
    return this.messages.length;
  }

  messageAt(sequence: number): ChatItem | undefined {
    return this.messages.find((item, index) => (item.sequence ?? index) === sequence);
  }

  updateMessage(sequence: number, patch: Partial<ChatItem>): void {
    this.messages = this.messages.map((item, index) => {
      const itemSequence = item.sequence ?? index;
      return itemSequence === sequence ? { ...item, ...patch } : item;
    });
    this.postState();
  }

  focusInput(): void {
    this.view?.show?.(true);
    this.viewMode = 'chat';
    this.postState();
    this.view?.webview.postMessage({ type: 'focus' });
  }

  prefill(text: string): void {
    this.view?.show?.(true);
    this.viewMode = 'chat';
    this.postState();
    this.view?.webview.postMessage({ type: 'prefill', text });
  }

  insertComposerText(text: string): void {
    this.view?.webview.postMessage({ type: 'insertText', text });
  }

  private postState(): void {
    this.view?.webview.postMessage({
      type: 'state',
      loggedIn: this.loggedIn,
      busy: this.busy,
      messages: this.messages,
      conversations: this.conversations,
      activeConversationId: this.activeConversationId,
      viewMode: this.viewMode,
      attachments: this.attachments.map((item) => ({ kind: item.kind, label: item.label })),
      locale: uiLocale(),
      strings: chatStrings()
    });
  }

  private html(webview: vscode.Webview): string {
    const style = webview.asWebviewUri(vscode.Uri.joinPath(this.extensionUri, 'media', 'chat.css'));
    const script = webview.asWebviewUri(vscode.Uri.joinPath(this.extensionUri, 'media', 'chat.js'));
    const katexStyle = webview.asWebviewUri(vscode.Uri.joinPath(this.extensionUri, 'media', 'katex', 'katex.min.css'));
    const katexScript = webview.asWebviewUri(vscode.Uri.joinPath(this.extensionUri, 'media', 'katex', 'katex.min.js'));
    const nonce = crypto.randomBytes(16).toString('base64');
    const strings = chatStrings();
    return `<!DOCTYPE html>
<html lang="${escapeHtml(uiLocale())}">
<head>
  <meta charset="UTF-8">
  <meta http-equiv="Content-Security-Policy" content="default-src 'none'; style-src ${webview.cspSource}; style-src-attr 'unsafe-inline'; font-src ${webview.cspSource}; script-src 'nonce-${nonce}';">
  <meta name="viewport" content="width=device-width, initial-scale=1.0">
  <link rel="stylesheet" href="${katexStyle}">
  <link rel="stylesheet" href="${style}">
  <title>Bella</title>
</head>
<body>
  <header id="toolbar" hidden>
    <span id="conversation-title"></span>
  </header>
  <section id="conversation-list" hidden></section>
  <main id="messages"></main>
  <div id="actions" class="actions" hidden>
    <button id="attach-project" class="link-button" type="button">${escapeHtml(strings.attachProject)}</button>
    <button id="attach-selection" class="link-button" type="button">${escapeHtml(strings.attachSelection)}</button>
    <button id="show-conversations" class="link-button" type="button">${escapeHtml(strings.conversations)}</button>
    <button id="new-conversation" class="link-button" type="button">${escapeHtml(strings.newConversation)}</button>
    <button id="logout" class="link-button" type="button">${escapeHtml(strings.logout)}</button>
  </div>
  <button id="login" type="button">${escapeHtml(strings.login)}</button>
  <form id="composer" class="composer" hidden>
    <div class="composer-box">
      <div id="attachments" class="attachments" hidden></div>
      <textarea id="prompt" placeholder="${escapeHtml(strings.placeholder)}" rows="3"></textarea>
    </div>
    <button id="send" type="button">${escapeHtml(strings.send)}</button>
  </form>
  <script nonce="${nonce}" src="${katexScript}"></script>
  <script nonce="${nonce}" src="${script}"></script>
</body>
</html>`;
  }
}

function escapeHtml(value: string): string {
  return value
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;');
}
