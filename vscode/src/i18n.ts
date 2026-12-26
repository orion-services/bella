import * as fs from 'fs';
import * as path from 'path';
import * as vscode from 'vscode';

type Catalog = Record<string, string>;
type Language = 'pt' | 'en' | 'es';

export interface ChatStrings {
  attachProject: string;
  attachSelection: string;
  conversations: string;
  newConversation: string;
  logout: string;
  login: string;
  placeholder: string;
  send: string;
  yourConversations: string;
  conversation: string;
  noConversations: string;
  untitled: string;
  emptyLoggedIn: string;
  emptyLoggedOut: string;
  you: string;
  processing: string;
  like: string;
  liked: string;
  copy: string;
  copied: string;
  removeAttachment: string;
  codeSelection: string;
  terminalSelection: string;
}

let catalog: Catalog = {};
let fallback: Catalog = {};
let language: Language = 'pt';
let locale = 'pt-BR';

export function initI18n(extensionPath: string): void {
  language = resolveLanguage(vscode.env.language);
  locale = language === 'en' ? 'en' : language === 'es' ? 'es' : 'pt-BR';
  fallback = readCatalog(extensionPath, 'pt');
  catalog = language === 'pt' ? fallback : readCatalog(extensionPath, language);
}

export function t(key: string, ...args: Array<string | number>): string {
  const template = catalog[key] ?? fallback[key] ?? key;
  return template.replace(/\{(\d+)\}/g, (_, index) => String(args[Number(index)] ?? ''));
}

export function uiLocale(): string {
  return locale;
}

export function chatStrings(): ChatStrings {
  return {
    attachProject: t('chat.attachProject'),
    attachSelection: t('chat.attachSelection'),
    conversations: t('chat.conversations'),
    newConversation: t('chat.newConversation'),
    logout: t('chat.logout'),
    login: t('chat.login'),
    placeholder: t('chat.placeholder'),
    send: t('chat.send'),
    yourConversations: t('chat.yourConversations'),
    conversation: t('chat.conversation'),
    noConversations: t('chat.noConversations'),
    untitled: t('chat.untitled'),
    emptyLoggedIn: t('chat.emptyLoggedIn'),
    emptyLoggedOut: t('chat.emptyLoggedOut'),
    you: t('chat.you'),
    processing: t('chat.processing'),
    like: t('chat.like'),
    liked: t('chat.liked'),
    copy: t('chat.copy'),
    copied: t('chat.copied'),
    removeAttachment: t('chat.removeAttachment'),
    codeSelection: t('chat.codeSelection'),
    terminalSelection: t('chat.terminalSelection')
  };
}

function resolveLanguage(raw: string): Language {
  const value = (raw || '').toLowerCase();
  if (value.startsWith('en')) {
    return 'en';
  }
  if (value.startsWith('es')) {
    return 'es';
  }
  if (value.startsWith('pt')) {
    return 'pt';
  }
  return 'pt';
}

function readCatalog(extensionPath: string, lang: Language): Catalog {
  const file = path.join(extensionPath, 'l10n', `${lang}.json`);
  try {
    return JSON.parse(fs.readFileSync(file, 'utf8')) as Catalog;
  } catch {
    return {};
  }
}
