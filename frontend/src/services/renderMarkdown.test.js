import test from 'node:test';
import assert from 'node:assert/strict';

import { renderMarkdown } from './renderMarkdown.js';

test('keeps bold and lists as markdown', () => {
  const html = renderMarkdown('**negrito**\n\n- um\n- dois');

  assert.match(html, /<strong>negrito<\/strong>/);
  assert.match(html, /<ul>/);
  assert.match(html, /<li>um<\/li>/);
  assert.match(html, /<li>dois<\/li>/);
});

test('strips script and javascript links', () => {
  const html = renderMarkdown('<script>alert(1)</script>\n\n[bad](javascript:alert(1))\n\n[ok](https://example.com)');

  assert.doesNotMatch(html, /<script/i);
  assert.doesNotMatch(html, /javascript:/i);
  assert.match(html, /https:\/\/example.com/);
});

test('opens links in a new tab', () => {
  const html = renderMarkdown('[site](https://cpw2.rpmhub.dev)');

  assert.match(html, /<a target="_blank" rel="noopener noreferrer" href="https:\/\/cpw2\.rpmhub\.dev">site<\/a>/);
});

test('renders inline and display latex', () => {
  const html = renderMarkdown('A energia é $E = mc^2$.\n\n$$\n\\frac{a}{b}\n$$');

  assert.match(html, /A energia é <span class="katex">/);
  assert.match(html, /class="katex-display"/);
  assert.match(html, /<mfrac>/);
  assert.doesNotMatch(html, /\$\$/);
  assert.doesNotMatch(html, /\$E = mc\^2\$/);
});

test('renders paren and bracket delimiters', () => {
  const html = renderMarkdown('Inline \\(a+b\\) e bloco \\[c+d\\].');

  assert.match(html, /class="katex"/);
  assert.match(html, /class="katex-display"/);
});

test('does not turn underscores inside latex into italics', () => {
  const html = renderMarkdown('$a_b$');

  assert.match(html, /class="katex"/);
  assert.doesNotMatch(html, /<em>/);
});

test('leaves dollars inside fenced code alone', () => {
  const html = renderMarkdown('```js\nconst x = "$10";\n```');

  assert.doesNotMatch(html, /class="katex"/);
  assert.match(html, /\$10/);
});

test('leaves an unclosed dollar as text', () => {
  const html = renderMarkdown('custa $10 reais');

  assert.doesNotMatch(html, /class="katex"/);
  assert.match(html, /\$10/);
});

test('does not throw when the formula is invalid', () => {
  const html = renderMarkdown('$\\frac{$');

  assert.equal(typeof html, 'string');
  assert.match(html, /katex/);
});
