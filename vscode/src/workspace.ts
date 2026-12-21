import * as path from 'path';
import * as vscode from 'vscode';

const INCLUDE = '**/*.{js,ts,jsx,tsx,vue,html,css,scss,java,xml,properties,json,md,sql,yml,yaml,txt,tex}';
const EXCLUDE = '**/{.git,node_modules,target,dist,build,coverage,.idea,.vscode}/**';
const SECRET_NAMES = new Set([
  '.env',
  '.env.local',
  'credentials.json',
  'gcp-oauth.keys.json',
  'keystore.jks',
  'keystore.p12'
]);
const MAX_FILES = 80;
const MAX_FILE_CHARS = 40_000;
const MAX_TOTAL_CHARS = 120_000;

export interface ProjectSnapshot {
  workspaceContext: string;
  activeFile?: string;
}

export async function collectProjectSnapshot(): Promise<ProjectSnapshot> {
  const folder = vscode.workspace.workspaceFolders?.[0];
  if (!folder) {
    throw new Error('Abra a pasta do projeto antes de usar \\project.');
  }

  const files = await vscode.workspace.findFiles(INCLUDE, EXCLUDE, MAX_FILES + 20);
  const unsaved = unsavedContents();
  const parts: string[] = [];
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
    if (isSecret(relative)) {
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
    total += block.length;
    included += 1;
    if (clipped.truncated) {
      truncated = true;
    }
  }

  if (parts.length === 0) {
    throw new Error('Não encontrei arquivos de texto no projeto aberto.');
  }

  let workspaceContext = parts.join('\n\n');
  if (truncated) {
    workspaceContext += '\n\n[snapshot truncado: nem todos os arquivos ou o conteúdo completo foram enviados]';
  }

  return {
    workspaceContext,
    activeFile: activeRelativePath(folder)
  };
}

export function parseAsk(input: string): { prompt: string; attachProject: boolean } {
  const trimmed = input.trim();
  if (trimmed === '\\project' || trimmed.startsWith('\\project ')) {
    const rest = trimmed.slice('\\project'.length).trim();
    return {
      attachProject: true,
      prompt: rest || 'O aluno anexou o projeto aberto.'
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

function isSecret(relative: string): boolean {
  const base = path.posix.basename(relative);
  return SECRET_NAMES.has(base) || base.endsWith('.pem') || base.endsWith('.p12') || base.endsWith('.jks');
}

function clip(text: string, max: number): { text: string; truncated: boolean } {
  if (text.length <= max) {
    return { text, truncated: false };
  }
  return { text: `${text.slice(0, max)}\n[arquivo truncado]`, truncated: true };
}
