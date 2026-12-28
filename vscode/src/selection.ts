import * as path from 'path';
import * as vscode from 'vscode';
import { t } from './i18n';

const MAX_SELECTION_CHARS = 20_000;
const CLIPBOARD_SENTINEL = '__bella_terminal_selection__';

let clipboardChain: Promise<void> = Promise.resolve();

export interface ChatAttachment {
  kind: 'code' | 'terminal' | 'project';
  label: string;
  text: string;
  file?: string;
}

export function terminalSelectionApiAvailable(): boolean {
  const terminal = vscode.window.activeTerminal ?? vscode.window.terminals[0];
  try {
    return Boolean(terminal && 'selection' in terminal);
  } catch {
    return false;
  }
}

export function currentTerminalSelectionText(): string | undefined {
  try {
    const terminal = vscode.window.activeTerminal as (vscode.Terminal & { selection?: unknown }) | undefined;
    if (!terminal || !('selection' in terminal) || typeof terminal.selection !== 'string') {
      return undefined;
    }
    return terminal.selection.trim() ? terminal.selection : undefined;
  } catch {
    return undefined;
  }
}

export function collectEditorSelection(): ChatAttachment | undefined {
  const editor = vscode.window.activeTextEditor;
  if (!editor || editor.selection.isEmpty) {
    return undefined;
  }
  const raw = editor.document.getText(editor.selection);
  if (!raw.trim()) {
    return undefined;
  }
  const start = editor.selection.start.line + 1;
  const end = editor.selection.end.line + 1;
  const file = editorFileLabel(editor.document);
  const name = path.basename(file) || t('chat.codeSelection');
  const range = start === end ? `${name}:${start}` : `${name}:${start}-${end}`;
  return {
    kind: 'code',
    label: range,
    file,
    text: clip(raw)
  };
}

export async function collectTerminalSelection(): Promise<ChatAttachment | undefined> {
  const terminal = vscode.window.activeTerminal;
  if (!terminal) {
    return undefined;
  }
  const selected = await readTerminalSelection();
  if (!selected?.trim()) {
    return undefined;
  }
  return {
    kind: 'terminal',
    label: terminal.name || t('chat.terminalSelection'),
    text: clip(selected)
  };
}

export async function collectCurrentSelections(): Promise<ChatAttachment[]> {
  const attachments: ChatAttachment[] = [];
  const editor = collectEditorSelection();
  if (editor) {
    attachments.push(editor);
  }
  const terminal = await collectTerminalSelection();
  if (terminal) {
    attachments.push(terminal);
  }
  return attachments;
}

export function editorSelectionText(): string | undefined {
  const editor = vscode.window.activeTextEditor;
  if (!editor || editor.selection.isEmpty) {
    return undefined;
  }
  const raw = editor.document.getText(editor.selection);
  return raw.trim() ? raw : undefined;
}

export async function pastedTextMatchesCurrentSelection(pasted: string): Promise<ChatAttachment | undefined> {
  const editorText = editorSelectionText();
  if (editorText && sameSelectionText(pasted, editorText)) {
    return collectEditorSelection();
  }
  const terminal = await collectTerminalSelection();
  if (terminal && sameSelectionText(pasted, terminal.text)) {
    return terminal;
  }
  return undefined;
}

function sameSelectionText(left: string, right: string): boolean {
  const normalizedLeft = normalizeSelectionText(left);
  const normalizedRight = normalizeSelectionText(right);
  return normalizedLeft === normalizedRight
    || normalizedLeft === normalizeSelectionText(clip(right))
    || normalizeSelectionText(clip(left)) === normalizedRight;
}

function normalizeSelectionText(text: string): string {
  return text.replace(/\r\n/g, '\n');
}

export function formatAttachments(attachments: ChatAttachment[]): string {
  return attachments
    .filter((attachment) => attachment.kind !== 'project')
    .map((attachment) => {
      if (attachment.kind === 'code') {
        return `--- ${t('selection.codeHeader', attachment.label)} ---\n${attachment.text}`;
      }
      return `--- ${t('selection.terminalHeader', attachment.label)} ---\n${attachment.text}`;
    }).join('\n\n');
}

async function readTerminalSelection(): Promise<string | undefined> {
  return withClipboardLock(async () => {
    const original = await vscode.env.clipboard.readText();
    try {
      await vscode.env.clipboard.writeText(CLIPBOARD_SENTINEL);
      await vscode.commands.executeCommand('workbench.action.terminal.copySelection');
      const copied = await vscode.env.clipboard.readText();
      if (!copied || copied === CLIPBOARD_SENTINEL) {
        return undefined;
      }
      return copied;
    } finally {
      await vscode.env.clipboard.writeText(original);
    }
  });
}

function withClipboardLock<T>(work: () => Promise<T>): Promise<T> {
  const run = clipboardChain.then(work, work);
  clipboardChain = run.then(() => undefined, () => undefined);
  return run;
}

function editorFileLabel(document: vscode.TextDocument): string {
  if (document.uri.scheme !== 'file') {
    return path.basename(document.fileName || document.uri.path) || t('chat.codeSelection');
  }
  const folder = vscode.workspace.getWorkspaceFolder(document.uri) ?? vscode.workspace.workspaceFolders?.[0];
  if (!folder) {
    return path.basename(document.uri.fsPath);
  }
  const relative = path.relative(folder.uri.fsPath, document.uri.fsPath).split(path.sep).join('/');
  return relative.startsWith('..') ? path.basename(document.uri.fsPath) : relative;
}

function clip(text: string): string {
  if (text.length <= MAX_SELECTION_CHARS) {
    return text;
  }
  return `${text.slice(0, MAX_SELECTION_CHARS)}\n${t('workspace.truncatedFile')}`;
}
