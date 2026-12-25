import { ChildProcessWithoutNullStreams, spawn } from 'child_process';
import * as fs from 'fs';
import * as path from 'path';
import * as vscode from 'vscode';

export class AddToChatOverlay implements vscode.Disposable {
  private process?: ChildProcessWithoutNullStreams;
  private visible = false;
  private stdoutBuffer = '';

  constructor(
    private readonly extensionPath: string,
    private readonly onClick: () => void,
    private readonly onTerminalSelection: (selected: boolean) => void
  ) {}

  start(): void {
    this.ensureProcess();
  }

  show(title: string, shortcut: string, pane: 'editor' | 'terminal'): void {
    const helper = this.ensureProcess();
    if (!helper) {
      return;
    }
    helper.stdin.write(`SHOW\t${sanitize(title)}\t${sanitize(shortcut)}\t${pane}\n`);
    this.visible = true;
  }

  hide(): void {
    if (!this.visible) {
      return;
    }
    this.process?.stdin.write('HIDE\n');
    this.visible = false;
  }

  dispose(): void {
    this.hide();
    this.process?.stdin.write('QUIT\n');
    this.process?.kill();
    this.process = undefined;
  }

  private ensureProcess(): ChildProcessWithoutNullStreams | undefined {
    if (this.process && !this.process.killed) {
      return this.process;
    }
    const binary = helperPath(this.extensionPath);
    if (!binary) {
      return undefined;
    }
    const child = spawn(binary, [], { stdio: ['pipe', 'pipe', 'pipe'] });
    child.stdout.setEncoding('utf8');
    child.stdout.on('data', (chunk: string) => {
      this.stdoutBuffer += chunk;
      const lines = this.stdoutBuffer.split(/\r?\n/);
      this.stdoutBuffer = lines.pop() ?? '';
      if (lines.includes('CLICK')) {
        this.onClick();
      }
      for (const line of lines) {
        if (line === 'TERMSEL\t1') {
          this.onTerminalSelection(true);
        } else if (line === 'TERMSEL\t0') {
          this.onTerminalSelection(false);
        }
      }
    });
    child.stderr.setEncoding('utf8');
    child.stderr.on('data', (chunk: string) => {
      console.error(`Bella overlay: ${chunk}`);
    });
    child.on('error', (error) => {
      console.error('Bella overlay failed to start', error);
    });
    child.on('exit', () => {
      if (this.process === child) {
        this.process = undefined;
        this.visible = false;
      }
    });
    this.process = child;
    return child;
  }
}

function helperPath(extensionPath: string): string | undefined {
  if (process.platform !== 'darwin') {
    return undefined;
  }
  const bundled = path.join(extensionPath, 'media', 'overlay-mac.app', 'Contents', 'MacOS', 'overlay-mac');
  if (fs.existsSync(bundled)) {
    return bundled;
  }
  const binary = path.join(extensionPath, 'media', 'overlay-mac');
  return fs.existsSync(binary) ? binary : undefined;
}

function sanitize(value: string): string {
  return value.replace(/[\t\r\n]/g, ' ').trim();
}
