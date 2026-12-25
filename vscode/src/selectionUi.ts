import * as vscode from 'vscode';
import { ChatViewProvider } from './chatView';
import { t } from './i18n';
import { AddToChatOverlay } from './overlay';
import { collectEditorSelection, setTerminalSelectionHint } from './selection';

let dismissConsumedSelection: (() => void) | undefined;

export function dismissAddToBellaButton(): void {
  dismissConsumedSelection?.();
}

export function registerSelectionUi(
  context: vscode.ExtensionContext,
  chat: ChatViewProvider
): void {
  let lastPane: 'editor' | 'terminal' = 'editor';
  let terminalSelected = false;
  let dismissedEditorKey: string | undefined;
  let terminalDismissed = false;

  const overlay = new AddToChatOverlay(
    context.extensionPath,
    () => {
      overlay.hide();
      void Promise.resolve(vscode.commands.executeCommand('bella.attachCurrentSelection')).then((attached) => {
        if (attached) {
          dismissConsumedSelection?.();
          return;
        }
        refresh();
      });
    },
    (selected) => {
      terminalSelected = selected;
      setTerminalSelectionHint(selected);
      if (selected) {
        lastPane = 'terminal';
        terminalDismissed = false;
      }
      refresh();
    }
  );

  const refresh = (): void => {
    if (!vscode.window.state.focused || chat.hasProjectAttachment()) {
      overlay.hide();
      return;
    }
    const editor = collectEditorSelection();
    const editorKey = editorSelectionKey();
    const editorAvailable = Boolean(editor && editorKey && editorKey !== dismissedEditorKey);
    const terminalAvailable = terminalSelected && !terminalDismissed;
    if (!editorAvailable && !terminalAvailable) {
      overlay.hide();
      return;
    }
    const pane = terminalAvailable && (!editorAvailable || lastPane === 'terminal') ? 'terminal' : 'editor';
    overlay.show(t('selection.addToChat'), shortcutLabel(), pane);
  };

  dismissConsumedSelection = () => {
    dismissedEditorKey = editorSelectionKey();
    terminalDismissed = terminalSelected;
    overlay.hide();
  };

  overlay.start();

  context.subscriptions.push(
    overlay,
    vscode.window.onDidChangeTextEditorSelection(() => {
      lastPane = 'editor';
      const key = editorSelectionKey();
      if (!key || key !== dismissedEditorKey) {
        dismissedEditorKey = undefined;
      }
      refresh();
    }),
    vscode.window.onDidChangeActiveTextEditor(refresh),
    vscode.window.onDidChangeActiveTerminal(refresh),
    vscode.window.onDidChangeWindowState(refresh),
    { dispose: () => { dismissConsumedSelection = undefined; } }
  );

  refresh();
}

function editorSelectionKey(): string | undefined {
  const editor = vscode.window.activeTextEditor;
  if (!editor || editor.selection.isEmpty) {
    return undefined;
  }
  const selection = editor.selection;
  return [
    editor.document.uri.toString(),
    selection.start.line,
    selection.start.character,
    selection.end.line,
    selection.end.character
  ].join(':');
}

function shortcutLabel(): string {
  return process.platform === 'darwin' ? '⌘⌥A' : 'Ctrl+Alt+A';
}
