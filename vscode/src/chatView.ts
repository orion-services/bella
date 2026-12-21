import * as vscode from 'vscode';

export interface ChatItem {
  role: 'user' | 'assistant';
  text: string;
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

  private postState(): void {
    this.view?.webview.postMessage({
      type: 'state',
      loggedIn: this.loggedIn,
      busy: this.busy,
      messages: this.messages,
      conversations: this.conversations,
      activeConversationId: this.activeConversationId,
      viewMode: this.viewMode
    });
  }

  private html(webview: vscode.Webview): string {
    const style = webview.asWebviewUri(vscode.Uri.joinPath(this.extensionUri, 'media', 'chat.css'));
    const script = webview.asWebviewUri(vscode.Uri.joinPath(this.extensionUri, 'media', 'chat.js'));
    const katexStyle = webview.asWebviewUri(vscode.Uri.joinPath(this.extensionUri, 'media', 'katex', 'katex.min.css'));
    const katexScript = webview.asWebviewUri(vscode.Uri.joinPath(this.extensionUri, 'media', 'katex', 'katex.min.js'));
    const nonce = String(Date.now());
    return `<!DOCTYPE html>
<html lang="pt-BR">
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
    <button id="show-conversations" class="secondary" type="button">Conversas</button>
    <span id="conversation-title"></span>
  </header>
  <section id="conversation-list" hidden></section>
  <main id="messages"></main>
  <button id="login" type="button">Entrar</button>
  <form id="composer" class="composer" hidden>
    <textarea id="prompt" placeholder="Pergunte à Bella. \\project anexa o projeto." rows="3"></textarea>
    <button id="send" type="button">Enviar</button>
  </form>
  <script nonce="${nonce}" src="${katexScript}"></script>
  <script nonce="${nonce}" src="${script}"></script>
</body>
</html>`;
  }
}
