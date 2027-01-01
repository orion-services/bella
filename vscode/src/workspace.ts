import * as path from 'path';
import * as vscode from 'vscode';
import { t } from './i18n';
import { isGitIgnored, isSecretPath } from './secrets';

const INCLUDE = '**/*.{js,ts,jsx,tsx,vue,html,css,scss,java,xml,properties,json,md,sql,yml,yaml,txt,tex}';
const EXCLUDE = '**/{.git,node_modules,target,dist,build,coverage,.idea,.vscode}/**';
const MAX_FILES = 80;
const MAX_FILE_CHARS = 40_000;
const MAX_TOTAL_CHARS = 120_000;

export interface ProjectSnapshot {
  workspaceContext: string;
  activeFile?: string;
  files: string[];
}

export async function collectProjectSnapshot(): Promise<ProjectSnapshot> {
  const folder = vscode.workspace.workspaceFolders?.[0];
  if (!folder) {
    throw new Error(t('error.openFolder'));
  }

  const files = await vscode.workspace.findFiles(INCLUDE, EXCLUDE, MAX_FILES + 20);
  const unsaved = unsavedContents();
  const gitignore = await readGitignore(folder);
  const parts: string[] = [];
  const includedFiles: string[] = [];
  let total = 0;
  let included = 0;
  let truncated = files.length > MAX_FILES;

  const sorted = [...files].sort((left, right) => left.fsPath.localeCompare(right.fsPath));
  for (const uri of sorted) {
    if (included >= MAX_FILES || total >= MAX_TOTAL_CHARS) {
      truncated = true;
      break;
    }
    const relative = relativePath(folder, uri);
    if (isSecretPath(relative) || isGitIgnored(relative, gitignore)) {
      continue;
    }
    const content = unsaved.get(uri.toString()) ?? await readFile(uri);
    if (content === undefined) {
      continue;
    }
    const clipped = clip(content, MAX_FILE_CHARS);
    const block = `--- ${relative} ---\n${clipped.text}`;
    if (total + block.length > MAX_TOTAL_CHARS) {
      truncated = true;
      break;
    }
    parts.push(block);
    includedFiles.push(relative);
    total += block.length;
    included += 1;
    if (clipped.truncated) {
      truncated = true;
    }
  }

  if (parts.length === 0) {
    throw new Error(t('error.noTextFiles'));
  }

  let workspaceContext = parts.join('\n\n');
  if (truncated) {
    workspaceContext += `\n\n${t('workspace.truncatedSnapshot')}`;
  }

  return {
    workspaceContext,
    activeFile: activeRelativePath(folder),
    files: includedFiles
  };
}

export async function confirmProjectSnapshot(snapshot: ProjectSnapshot): Promise<boolean> {
  const preview = snapshot.files.slice(0, 12).join('\n');
  const extra = snapshot.files.length > 12 ? `\n… +${snapshot.files.length - 12}` : '';
  const choice = await vscode.window.showWarningMessage(
    t('workspace.confirmSend', String(snapshot.files.length)),
    { modal: true, detail: `${preview}${extra}` },
    t('workspace.sendFiles')
  );
  return choice === t('workspace.sendFiles');
}

export function parseAsk(input: string): { prompt: string; attachProject: boolean } {
  const trimmed = input.trim();
  if (trimmed === '\\project' || trimmed.startsWith('\\project ')) {
    const rest = trimmed.slice('\\project'.length).trim();
    return {
      attachProject: true,
      prompt: rest || t('workspace.defaultPrompt')
    };
  }
  return { attachProject: false, prompt: trimmed };
}

function unsavedContents(): Map<string, string> {
  const contents = new Map<string, string>();
  for (const document of vscode.workspace.textDocuments) {
    if (document.isUntitled || document.uri.scheme !== 'file') {
      continue;
    }
    contents.set(document.uri.toString(), document.getText());
  }
  return contents;
}

async function readFile(uri: vscode.Uri): Promise<string | undefined> {
  try {
    const bytes = await vscode.workspace.fs.readFile(uri);
    if (bytes.includes(0)) {
      return undefined;
    }
    return Buffer.from(bytes).toString('utf8');
  } catch {
    return undefined;
  }
}

function relativePath(folder: vscode.WorkspaceFolder, uri: vscode.Uri): string {
  return path.relative(folder.uri.fsPath, uri.fsPath).split(path.sep).join('/');
}

function activeRelativePath(folder: vscode.WorkspaceFolder): string | undefined {
  const uri = vscode.window.activeTextEditor?.document.uri;
  if (!uri || uri.scheme !== 'file') {
    return undefined;
  }
  const relative = relativePath(folder, uri);
  return relative.startsWith('..') ? undefined : relative;
}

async function readGitignore(folder: vscode.WorkspaceFolder): Promise<string> {
  try {
    const uri = vscode.Uri.joinPath(folder.uri, '.gitignore');
    const bytes = await vscode.workspace.fs.readFile(uri);
    return Buffer.from(bytes).toString('utf8');
  } catch {
    return '';
  }
}

function clip(text: string, max: number): { text: string; truncated: boolean } {
  if (text.length <= max) {
    return { text, truncated: false };
  }
  return { text: `${text.slice(0, max)}\n${t('workspace.truncatedFile')}`, truncated: true };
}
