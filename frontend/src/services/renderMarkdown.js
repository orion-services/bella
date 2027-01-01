import { marked } from 'marked';
import hljs from 'highlight.js';
import katex from 'katex';
import DOMPurify from 'isomorphic-dompurify';

const baseRenderer = new marked.Renderer();

marked.use({
  renderer: {
    // Every link in an answer (including the "Fonte:" URL) opens in a new tab.
    link(href, title, text) {
      return baseRenderer
        .link(href, title, text)
        .replace(/^<a /, '<a target="_blank" rel="noopener noreferrer" ');
    }
  },
  breaks: true,
  gfm: true,
  highlight: function(code, lang) {
    const language = hljs.getLanguage(lang) ? lang : 'plaintext';
    try {
      return hljs.highlight(code, { language }).value;
    } catch (err) {
      return hljs.highlight(code, { language: 'plaintext' }).value;
    }
  }
});

const CODE_TOKEN = /\uE000CODE(\d+)\uE001/g;
const MATH_TOKEN = /\uE000MATH(\d+)\uE001/g;
const CODE_PATTERN = /```[\s\S]*?```|`[^`\n]+`/g;
const MATH_PATTERN = /\$\$([\s\S]+?)\$\$|\\\[([\s\S]+?)\\\]|\\\(([\s\S]+?)\\\)|(?<!\\)\$(?!\$)((?:\\.|[^$\n])+?)\$/g;

/**
 * Renders assistant Markdown, and KaTeX only for closed math segments.
 * Code is set aside first so a `$` inside it stays code. Math is set aside
 * next so `_` in a formula is not treated as Markdown emphasis.
 *
 * @param {string} text raw assistant text
 * @returns {string} HTML
 */
export function renderMarkdown(text) {
  try {
    if (!text) return '';

    const cleaned = cleanContent(text);
    if (!cleaned) return '';

    const normalized = normalizeIncompleteMarkdown(processLineBreaks(cleaned));
    const code = shieldCode(normalized);
    const math = extractMath(code.text);
    const markdown = restoreCode(math.text, code.blocks);
    return sanitize(injectMath(marked.parse(markdown), math.blocks));
  } catch (error) {
    console.error('Error rendering markdown:', error);
    return escapeHtml(text);
  }
}

function cleanContent(text) {
  return text.replace(/^data:\s*/gm, '');
}

function processLineBreaks(text) {
  return text
    .replace(/\r\n/g, '\n')
    .replace(/\r/g, '\n');
}

function normalizeIncompleteMarkdown(text) {
  const codeBlockMatches = text.match(/```/g);
  if (codeBlockMatches && codeBlockMatches.length % 2 !== 0) {
    return text + '\n```';
  }
  return text;
}

function shieldCode(text) {
  const blocks = [];
  const shielded = text.replace(CODE_PATTERN, (match) => {
    const token = `\uE000CODE${blocks.length}\uE001`;
    blocks.push(match);
    return token;
  });
  return { text: shielded, blocks };
}

function restoreCode(text, blocks) {
  return text.replace(CODE_TOKEN, (_, id) => blocks[Number(id)]);
}

function extractMath(text) {
  const blocks = [];
  const extracted = text.replace(MATH_PATTERN, (match, displayDollar, displayBracket, inlineParen, inlineDollar) => {
    const formula = (displayDollar ?? displayBracket ?? inlineParen ?? inlineDollar).trim();
    if (!formula) return match;

    const token = `\uE000MATH${blocks.length}\uE001`;
    blocks.push({
      formula,
      display: displayDollar != null || displayBracket != null
    });
    return token;
  });
  return { text: extracted, blocks };
}

function injectMath(html, blocks) {
  return html.replace(MATH_TOKEN, (_, id) => {
    const block = blocks[Number(id)];
    if (!block) return '';
    try {
      return katex.renderToString(block.formula, {
        displayMode: block.display,
        throwOnError: false,
        trust: false
      });
    } catch (error) {
      const raw = block.display ? `$$${block.formula}$$` : `$${block.formula}$`;
      return escapeHtml(raw);
    }
  });
}

function sanitize(html) {
  return DOMPurify.sanitize(html, {
    USE_PROFILES: { html: true, mathMl: true, svg: true },
    ADD_ATTR: ['target', 'rel'],
    ALLOWED_URI_REGEXP: /^(?:(?:https?|mailto):|[^a-z]|[a-z+.-]+(?:[^a-z+.\-:]|$))/i
  });
}

function escapeHtml(text) {
  return String(text ?? '')
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;');
}
