import * as vscode from 'vscode';
import { ChatViewProvider } from './chatView';
import { t } from './i18n';
import { AddToChatOverlay } from './overlay';
import { collectEditorSelection, setTerminalSelectionHint } from './selection';

export function registerSelectionUi(
  context: vscode.ExtensionContext,
  chat: ChatViewProvider
): void {
  let lastPane: 'editor' | 'terminal' = 'editor';
  let terminalSelected = false;

  const overlay = new AddToChatOverlay(
    context.extensionPath,
    () => {
      void vscode.commands.executeCommand('bella.attachCurrentSelection');
    },
    (selected) => {
      terminalSelected = selected;
      setTerminalSelectionHint(selected);
      if (selected) {
        lastPane = 'terminal';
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
    if (!editor && !terminalSelected) {
      overlay.hide();
      return;
    }
    const pane = terminalSelected && (!editor || lastPane === 'terminal') ? 'terminal' : 'editor';
    overlay.show(t('selection.addToChat'), shortcutLabel(), pane);
  };

  overlay.start();

  context.subscriptions.push(
    overlay,
    vscode.window.onDidChangeTextEditorSelection(() => {
      lastPane = 'editor';
      refresh();
    }),
    vscode.window.onDidChangeActiveTextEditor(refresh),
    vscode.window.onDidChangeActiveTerminal(refresh),
    vscode.window.onDidChangeWindowState(refresh)
  );

  refresh();
}

function shortcutLabel(): string {
  return process.platform === 'darwin' ? '⌘⌥A' : 'Ctrl+Alt+A';
}
