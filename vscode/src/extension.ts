import * as vscode from 'vscode';
import { BellaApi, isUserMessage, messageText } from './api';
import { loginWithDialogs, logout } from './auth';
import { ChatViewProvider } from './chatView';
import { UnauthorizedError } from './errors';
import { initI18n, t } from './i18n';
import { SessionStore } from './session';
import {
  ChatAttachment,
  collectCurrentSelections,
  collectEditorSelection,
  collectTerminalSelection,
  formatAttachments
} from './selection';
import { collectProjectSnapshot, parseAsk } from './workspace';

export async function activate(context: vscode.ExtensionContext): Promise<void> {
  initI18n(context.extensionPath);
  const session = new SessionStore(context);
  const api = new BellaApi(() => session.getToken());
  const chat = new ChatViewProvider(context.extensionUri);

  chat.onMessage = async (message) => {
    if (message.type === 'ready') {
      chat.setLoggedIn(Boolean(await session.getToken()));
      if (await session.getToken()) {
        await restoreConversation(session, api, chat);
      }
      return;
    }
    if (message.type === 'login') {
      const ok = await loginWithDialogs(session);
      chat.setLoggedIn(ok);
      if (ok) {
        await restoreConversation(session, api, chat);
      }
      return;
    }
    if (message.type === 'logout') {
      await logout(session);
      chat.setLoggedIn(false);
      return;
    }
    if (message.type === 'attachProject') {
      if (await ensureLoggedIn(session, api, chat)) {
        chat.prefill('\\project ');
      }
      return;
    }
    if (message.type === 'attachSelection') {
      if (await ensureLoggedIn(session, api, chat)) {
        await attachCurrentSelections(chat);
      }
      return;
    }
    if (message.type === 'removeAttachment' && message.kind) {
      chat.removeAttachment(message.kind);
      return;
    }
    if (message.type === 'newConversation') {
      if (await ensureLoggedIn(session, api, chat)) {
        try {
          await startConversation(session, api, chat, true);
        } catch (error) {
          await handleError(error, session, api, chat);
        }
      }
      return;
    }
    if (message.type === 'send' && message.text) {
      await ask(session, api, chat, message.text);
    }
    if (message.type === 'showConversations') {
      await showConversationList(session, api, chat);
    }
    if (message.type === 'openConversation' && message.id) {
      await openConversation(session, api, chat, message.id);
    }
    if (message.type === 'copy' && message.sequence != null) {
      await copyReply(session, api, chat, message.sequence);
    }
    if (message.type === 'like' && message.sequence != null) {
      await likeReply(session, api, chat, message.sequence);
    }
  };

  context.subscriptions.push(
    vscode.window.registerWebviewViewProvider(ChatViewProvider.viewId, chat, {
      webviewOptions: { retainContextWhenHidden: true }
    })
  );

  const loggedIn = Boolean(await session.getToken());
  await vscode.commands.executeCommand('setContext', 'bella.loggedIn', loggedIn);
  chat.setLoggedIn(loggedIn);

  context.subscriptions.push(
    vscode.commands.registerCommand('bella.login', async () => {
      const ok = await loginWithDialogs(session);
      chat.setLoggedIn(ok);
      if (ok) {
        await restoreConversation(session, api, chat);
      }
    }),
    vscode.commands.registerCommand('bella.logout', async () => {
      await logout(session);
      chat.setLoggedIn(false);
    }),
    vscode.commands.registerCommand('bella.ask', () => {
      chat.focusInput();
    }),
    vscode.commands.registerCommand('bella.attachProject', async () => {
      if (await ensureLoggedIn(session, api, chat)) {
        chat.prefill('\\project ');
      }
    }),
    vscode.commands.registerCommand('bella.attachSelection', async () => {
      if (await ensureLoggedIn(session, api, chat)) {
        await attachEditorSelection(chat);
      }
    }),
    vscode.commands.registerCommand('bella.attachTerminalSelection', async () => {
      if (await ensureLoggedIn(session, api, chat)) {
        await attachTerminalSelection(chat);
      }
    }),
    vscode.commands.registerCommand('bella.attachCurrentSelection', async () => {
      if (await ensureLoggedIn(session, api, chat)) {
        await attachCurrentSelections(chat);
      }
    }),
    vscode.commands.registerCommand('bella.newConversation', async () => {
      if (await ensureLoggedIn(session, api, chat)) {
        try {
          await startConversation(session, api, chat, true);
        } catch (error) {
          await handleError(error, session, api, chat);
        }
      }
    })
  );

  if (loggedIn) {
    await restoreConversation(session, api, chat);
  }
}

export function deactivate(): void {}

async function ask(
  session: SessionStore,
  api: BellaApi,
  chat: ChatViewProvider,
  rawText: string
): Promise<void> {
  if (!(await ensureLoggedIn(session, api, chat))) {
    return;
  }

  const parsed = parseAsk(rawText);
  const attachments = chat.attachmentsSnapshot();
  if (!parsed.prompt) {
    return;
  }

  try {
    chat.setBusy(true);
    chat.setViewMode('chat');
    const conversationId = await startConversation(session, api, chat, false);
    let workspaceContext: string | undefined;
    let activeFile: string | undefined;
    if (parsed.attachProject) {
      const snapshot = await collectProjectSnapshot();
      workspaceContext = snapshot.workspaceContext;
      activeFile = snapshot.activeFile;
    }
    if (attachments.length > 0) {
      const selectionContext = formatAttachments(attachments);
      workspaceContext = workspaceContext
        ? `${workspaceContext}\n\n${selectionContext}`
        : selectionContext;
      activeFile = activeFile ?? attachments.find((item) => item.kind === 'code')?.file;
    }

    const userSequence = chat.messageCount();
    chat.addMessage({
      role: 'user',
      text: userVisiblePrompt(parsed.attachProject, parsed.prompt, attachments),
      sequence: userSequence,
      copied: false,
      liked: false
    });
    chat.addMessage({
      role: 'assistant',
      text: '',
      sequence: userSequence + 1,
      copied: false,
      liked: false
    });

    let reply = '';
    await api.streamChat(conversationId, parsed.prompt, workspaceContext, activeFile, (chunk) => {
      reply += chunk;
      chat.updateLast(reply);
    });
    if (!reply) {
      chat.updateLast(t('chat.noReply'));
    }
    chat.clearAttachments();
    await refreshConversations(session, api, chat);
  } catch (error) {
    await handleError(error, session, api, chat);
  } finally {
    chat.setBusy(false);
  }
}

async function attachEditorSelection(chat: ChatViewProvider): Promise<void> {
  const attachment = collectEditorSelection();
  if (!attachment) {
    vscode.window.showWarningMessage(t('error.noEditorSelection'));
    return;
  }
  chat.upsertAttachment(attachment);
  chat.focusInput();
}

async function attachTerminalSelection(chat: ChatViewProvider): Promise<void> {
  const attachment = await collectTerminalSelection();
  if (!attachment) {
    vscode.window.showWarningMessage(t('error.noTerminalSelection'));
    return;
  }
  chat.upsertAttachment(attachment);
  chat.focusInput();
}

async function attachCurrentSelections(chat: ChatViewProvider): Promise<void> {
  const attachments = await collectCurrentSelections();
  if (attachments.length === 0) {
    vscode.window.showWarningMessage(t('error.noSelection'));
    return;
  }
  for (const attachment of attachments) {
    chat.upsertAttachment(attachment);
  }
  chat.focusInput();
}

function userVisiblePrompt(attachProject: boolean, prompt: string, attachments: ChatAttachment[]): string {
  const labels = attachments.map((item) => item.label);
  const prefix = [
    attachProject ? '\\project' : '',
    labels.length > 0 ? `[${labels.join(', ')}]` : ''
  ].filter(Boolean).join(' ');
  return prefix ? `${prefix} ${prompt}` : prompt;
}

async function ensureLoggedIn(
  session: SessionStore,
  api: BellaApi,
  chat: ChatViewProvider
): Promise<boolean> {
  if (await session.getToken()) {
    chat.setLoggedIn(true);
    return true;
  }
  const ok = await loginWithDialogs(session);
  chat.setLoggedIn(ok);
  if (ok) {
    await restoreConversation(session, api, chat);
  }
  return ok;
}

async function restoreConversation(
  session: SessionStore,
  api: BellaApi,
  chat: ChatViewProvider
): Promise<void> {
  try {
    await startConversation(session, api, chat, false);
    chat.setViewMode('chat');
  } catch (error) {
    await handleError(error, session, api, chat);
  }
}

async function showConversationList(
  session: SessionStore,
  api: BellaApi,
  chat: ChatViewProvider
): Promise<void> {
  if (!(await ensureLoggedIn(session, api, chat))) {
    return;
  }
  try {
    await refreshConversations(session, api, chat);
    chat.setViewMode('list');
  } catch (error) {
    await handleError(error, session, api, chat);
  }
}

async function openConversation(
  session: SessionStore,
  api: BellaApi,
  chat: ChatViewProvider,
  conversationId: string
): Promise<void> {
  if (!(await ensureLoggedIn(session, api, chat))) {
    return;
  }
  try {
    await loadConversation(session, api, chat, conversationId);
    chat.setViewMode('chat');
  } catch (error) {
    await handleError(error, session, api, chat);
  }
}

async function refreshConversations(
  session: SessionStore,
  api: BellaApi,
  chat: ChatViewProvider
): Promise<void> {
  const user = await session.getUser();
  if (!user?.id) {
    return;
  }
  const conversations = await api.listConversations(user.id);
  chat.setConversations(conversations.map((conversation) => ({
    id: conversation.id,
    title: conversation.title,
    startedAt: conversation.startedAt
  })));
  chat.setActiveConversation(session.getConversationId());
}

async function startConversation(
  session: SessionStore,
  api: BellaApi,
  chat: ChatViewProvider,
  forceNew: boolean
): Promise<string> {
  const user = await session.getUser();
  if (!user?.id) {
    throw new UnauthorizedError(t('error.loginRequired'));
  }

  await refreshConversations(session, api, chat);

  if (!forceNew) {
    const existing = session.getConversationId();
    if (existing) {
      await loadConversation(session, api, chat, existing);
      return existing;
    }
    const conversations = await api.listConversations(user.id);
    if (conversations[0]?.id) {
      await loadConversation(session, api, chat, conversations[0].id);
      return conversations[0].id;
    }
  }

  const conversation = await api.createConversation(user.id, 'VS Code');
  await session.setConversationId(conversation.id);
  chat.setActiveConversation(conversation.id);
  chat.setMessages([]);
  chat.setViewMode('chat');
  await refreshConversations(session, api, chat);
  return conversation.id;
}

async function loadConversation(
  session: SessionStore,
  api: BellaApi,
  chat: ChatViewProvider,
  conversationId: string
): Promise<void> {
  const user = await session.getUser();
  if (!user?.id) {
    throw new UnauthorizedError(t('error.loginRequired'));
  }
  const memory = await api.getMemory(user.id, conversationId);
  await session.setConversationId(conversationId);
  chat.setActiveConversation(conversationId);
  chat.setMessages((memory?.messages || []).map((message, index) => ({
    role: isUserMessage(message) ? 'user' as const : 'assistant' as const,
    text: messageText(message),
    sequence: index,
    copied: message.copied === true,
    liked: message.liked === true
  })));
}

async function copyReply(
  session: SessionStore,
  api: BellaApi,
  chat: ChatViewProvider,
  sequence: number
): Promise<void> {
  const conversationId = session.getConversationId();
  const item = chat.messageAt(sequence);
  if (!conversationId || !item || item.role !== 'assistant' || !item.text) {
    return;
  }

  try {
    await vscode.env.clipboard.writeText(item.text);
  } catch (error) {
    await handleError(error, session, api, chat);
    return;
  }

  chat.updateMessage(sequence, { copied: true });
  try {
    await api.markMessageCopied(conversationId, sequence);
  } catch (error) {
    chat.updateMessage(sequence, { copied: false });
    await handleError(error, session, api, chat);
  }
}

async function likeReply(
  session: SessionStore,
  api: BellaApi,
  chat: ChatViewProvider,
  sequence: number
): Promise<void> {
  const conversationId = session.getConversationId();
  const item = chat.messageAt(sequence);
  if (!conversationId || !item || item.role !== 'assistant' || item.liked) {
    return;
  }

  chat.updateMessage(sequence, { liked: true });
  try {
    await api.markMessageLiked(conversationId, sequence);
  } catch (error) {
    chat.updateMessage(sequence, { liked: false });
    await handleError(error, session, api, chat);
  }
}

async function handleError(
  error: unknown,
  session: SessionStore,
  api: BellaApi,
  chat: ChatViewProvider
): Promise<void> {
  if (error instanceof UnauthorizedError) {
    await logout(session);
    chat.setLoggedIn(false);
    vscode.window.showWarningMessage(t('error.sessionExpired'));
    const ok = await loginWithDialogs(session);
    chat.setLoggedIn(ok);
    if (ok) {
      await restoreConversation(session, api, chat);
    }
    return;
  }
  const message = error instanceof Error ? error.message : t('error.unexpected');
  vscode.window.showErrorMessage(`Bella: ${message}`);
}
