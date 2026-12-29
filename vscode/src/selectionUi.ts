import * as vscode from 'vscode';
import { ChatViewProvider } from './chatView';
import { t } from './i18n';
import {
  collectEditorSelection,
  currentTerminalSelectionText,
  terminalSelectionApiAvailable
} from './selection';

const TERMINAL_SELECTION_POLL_MS = 250;

let dismissConsumedSelection: (() => void) | undefined;
let refreshAddToBellaButtonState: (() => void) | undefined;

export function dismissAddToBellaButton(): void {
  dismissConsumedSelection?.();
}

export function refreshAddToBellaButton(): void {
  refreshAddToBellaButtonState?.();
}

export function registerSelectionUi(
  context: vscode.ExtensionContext,
  chat: ChatViewProvider
): void {
  let lastPane: 'editor' | 'terminal' = paneFromWorkbench();
  let dismissedEditorKey: string | undefined;
  let dismissedTerminalText: string | undefined;
  let terminalDismissed = false;

  const status = vscode.window.createStatusBarItem(vscode.StatusBarAlignment.Right, 100);
  status.command = 'bella.attachCurrentSelection';
  status.name = t('selection.addToChat');

  const refresh = (): void => {
    status.text = '$(orion-bella) Bella';
    status.tooltip = t('selection.addToChat');
    if (!vscode.window.state.focused || chat.hasProjectAttachment()) {
      status.hide();
      return;
    }
    const editor = collectEditorSelection();
    const editorKey = editorSelectionKey();
    const editorAvailable = Boolean(editor && editorKey && editorKey !== dismissedEditorKey);
    const terminalText = currentTerminalSelectionText();
    if (terminalText && terminalText !== dismissedTerminalText) {
      terminalDismissed = false;
    }
    const terminalAvailable = terminalSelectionApiAvailable()
      ? Boolean(terminalText) && !terminalDismissed
      : Boolean(vscode.window.activeTerminal) && lastPane === 'terminal' && !terminalDismissed;
    if (!editorAvailable && !terminalAvailable) {
      status.hide();
      return;
    }
    status.show();
  };

  const markEditor = (): void => {
    lastPane = 'editor';
    refresh();
  };

  const markTerminal = (): void => {
    lastPane = 'terminal';
    terminalDismissed = false;
    refresh();
  };

  const syncTerminalTab = (): void => {
    const tab = vscode.window.tabGroups.activeTabGroup.activeTab;
    if (tab?.input instanceof vscode.TabInputTerminal) {
      markTerminal();
      return;
    }
    refresh();
  };

  dismissConsumedSelection = () => {
    dismissedEditorKey = editorSelectionKey();
    dismissedTerminalText = currentTerminalSelectionText();
    terminalDismissed = Boolean(dismissedTerminalText) || lastPane === 'terminal';
    status.hide();
  };

  const poll = setInterval(refresh, TERMINAL_SELECTION_POLL_MS);

  context.subscriptions.push(
    status,
    { dispose: () => clearInterval(poll) },
    vscode.window.onDidChangeTextEditorSelection(() => {
      lastPane = 'editor';
      const key = editorSelectionKey();
      if (!key || key !== dismissedEditorKey) {
        dismissedEditorKey = undefined;
      }
      refresh();
    }),
    vscode.window.onDidChangeActiveTextEditor((editor) => {
      if (editor) {
        markEditor();
        return;
      }
      if (vscode.window.activeTerminal) {
        markTerminal();
        return;
      }
      refresh();
    }),
    vscode.window.onDidChangeActiveTerminal((terminal) => {
      if (terminal) {
        markTerminal();
        return;
      }
      if (lastPane === 'terminal') {
        lastPane = paneFromWorkbench();
      }
      refresh();
    }),
    vscode.window.onDidOpenTerminal(() => {
      markTerminal();
    }),
    vscode.window.onDidChangeTerminalState(refresh),
    vscode.window.tabGroups.onDidChangeTabs(syncTerminalTab),
    vscode.window.tabGroups.onDidChangeTabGroups(syncTerminalTab),
    vscode.window.onDidChangeWindowState(refresh),
    { dispose: () => {
      dismissConsumedSelection = undefined;
      refreshAddToBellaButtonState = undefined;
    } }
  );

  refreshAddToBellaButtonState = refresh;
  refresh();
}

function paneFromWorkbench(): 'editor' | 'terminal' {
  const tab = vscode.window.tabGroups.activeTabGroup.activeTab;
  if (tab?.input instanceof vscode.TabInputTerminal) {
    return 'terminal';
  }
  if (!vscode.window.activeTextEditor && vscode.window.activeTerminal) {
    return 'terminal';
  }
  return 'editor';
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
