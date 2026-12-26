const { execFileSync } = require('child_process');
const fs = require('fs');
const path = require('path');

const root = path.join(__dirname, '..');
const media = path.join(root, 'media');
const app = path.join(media, 'overlay-mac.app');
const macos = path.join(app, 'Contents', 'MacOS');
const binary = path.join(macos, 'overlay-mac');

if (process.platform !== 'darwin') {
  process.exit(0);
}

fs.rmSync(path.join(media, 'overlay-mac'), { force: true });
fs.mkdirSync(macos, { recursive: true });
fs.copyFileSync(path.join(root, 'native', 'Info.plist'), path.join(app, 'Contents', 'Info.plist'));

const source = path.join(root, 'native', 'overlay-mac.swift');
const arm64 = path.join(macos, 'overlay-mac-arm64');
const x86_64 = path.join(macos, 'overlay-mac-x86_64');
execFileSync('swiftc', ['-O', '-target', 'arm64-apple-macos12', '-o', arm64, source], { stdio: 'inherit' });
execFileSync('swiftc', ['-O', '-target', 'x86_64-apple-macos12', '-o', x86_64, source], { stdio: 'inherit' });
execFileSync('lipo', ['-create', '-output', binary, arm64, x86_64], { stdio: 'inherit' });
fs.rmSync(arm64, { force: true });
fs.rmSync(x86_64, { force: true });
fs.chmodSync(binary, 0o755);
try {
  execFileSync('codesign', ['-s', '-', '--force', '--deep', app], { stdio: 'inherit' });
} catch {
  // Ad-hoc signing is best-effort; the helper can still run unsigned in development.
}
