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
execFileSync(
  'swiftc',
  ['-O', '-o', binary, path.join(root, 'native', 'overlay-mac.swift')],
  { stdio: 'inherit' }
);
fs.chmodSync(binary, 0o755);
try {
  execFileSync('codesign', ['-s', '-', '--force', '--deep', app], { stdio: 'inherit' });
} catch {
  // Ad-hoc signing is best-effort; the helper can still run unsigned in development.
}
