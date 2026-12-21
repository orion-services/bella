const fs = require('fs');
const path = require('path');

const source = path.join(__dirname, '..', 'node_modules', 'katex', 'dist');
const target = path.join(__dirname, '..', 'media', 'katex');

if (!fs.existsSync(source)) {
  throw new Error('KaTeX is not installed. Run npm install in vscode/.');
}

fs.rmSync(target, { recursive: true, force: true });
fs.mkdirSync(target, { recursive: true });
fs.copyFileSync(path.join(source, 'katex.min.js'), path.join(target, 'katex.min.js'));
fs.copyFileSync(path.join(source, 'katex.min.css'), path.join(target, 'katex.min.css'));
fs.cpSync(path.join(source, 'fonts'), path.join(target, 'fonts'), { recursive: true });
