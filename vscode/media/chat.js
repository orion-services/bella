const vscode = acquireVsCodeApi();
const messagesEl = document.getElementById('messages');
const composer = document.getElementById('composer');
const input = document.getElementById('prompt');
const sendButton = document.getElementById('send');
const loginButton = document.getElementById('login');
const toolbar = document.getElementById('toolbar');
const conversationList = document.getElementById('conversation-list');
const conversationTitle = document.getElementById('conversation-title');
const showConversationsButton = document.getElementById('show-conversations');

let busy = false;

loginButton.addEventListener('click', () => vscode.postMessage({ type: 'login' }));
showConversationsButton.addEventListener('click', () => vscode.postMessage({ type: 'showConversations' }));
sendButton.addEventListener('click', send);
input.addEventListener('keydown', (event) => {
  if (event.key === 'Enter' && !event.shiftKey) {
    event.preventDefault();
    send();
  }
});

window.addEventListener('message', (event) => {
  const message = event.data;
  if (message.type === 'state') {
    render(message);
  }
  if (message.type === 'focus') {
    input.focus();
  }
  if (message.type === 'prefill') {
    input.value = message.text || '';
    input.focus();
  }
});

vscode.postMessage({ type: 'ready' });

function send() {
  const text = input.value.trim();
  if (!text || busy) {
    return;
  }
  input.value = '';
  vscode.postMessage({ type: 'send', text });
}

function render(state) {
  busy = Boolean(state.busy);
  const loggedIn = Boolean(state.loggedIn);
  const showingList = loggedIn && state.viewMode === 'list';
  loginButton.hidden = loggedIn;
  toolbar.hidden = !loggedIn;
  conversationList.hidden = !showingList;
  messagesEl.hidden = showingList;
  composer.hidden = !loggedIn || showingList;
  sendButton.disabled = busy;
  input.disabled = busy;
  showConversationsButton.disabled = busy;
  conversationTitle.textContent = showingList
    ? 'Suas conversas'
    : conversationLabel(state);

  if (!loggedIn) {
    conversationList.replaceChildren();
    renderMessages(state);
    return;
  }

  if (showingList) {
    renderConversations(state);
    return;
  }

  renderMessages(state);
}

function conversationLabel(state) {
  const current = (state.conversations || []).find((item) => item.id === state.activeConversationId);
  return current?.title || 'Conversa';
}

function renderConversations(state) {
  conversationList.replaceChildren();
  const conversations = state.conversations || [];
  if (conversations.length === 0) {
    const empty = document.createElement('div');
    empty.className = 'empty';
    empty.textContent = 'Nenhuma conversa ainda. Use Nova conversa para começar.';
    conversationList.appendChild(empty);
    return;
  }

  for (const conversation of conversations) {
    const button = document.createElement('button');
    button.type = 'button';
    button.className = 'conversation-item';
    if (conversation.id === state.activeConversationId) {
      button.classList.add('active');
    }
    const title = document.createElement('span');
    title.className = 'conversation-item-title';
    title.textContent = conversation.title || 'Sem título';
    const date = document.createElement('span');
    date.className = 'conversation-item-date';
    date.textContent = formatDate(conversation.startedAt);
    button.append(title, date);
    button.addEventListener('click', () => {
      vscode.postMessage({ type: 'openConversation', id: conversation.id });
    });
    conversationList.appendChild(button);
  }
}

function renderMessages(state) {
  messagesEl.hidden = false;
  messagesEl.replaceChildren();
  if (!state.messages || state.messages.length === 0) {
    const empty = document.createElement('div');
    empty.className = 'empty';
    empty.textContent = state.loggedIn
      ? 'Escreva uma pergunta. Use \\project para anexar o projeto aberto.'
      : 'Entre para conversar com a Bella.';
    messagesEl.appendChild(empty);
    return;
  }

  const lastIndex = state.messages.length - 1;
  for (const [index, item] of state.messages.entries()) {
    const bubble = document.createElement('article');
    bubble.className = `bubble ${item.role}`;
    const who = document.createElement('span');
    who.className = 'who';
    who.textContent = item.role === 'user' ? 'Você' : 'Bella';
    const body = document.createElement('div');
    const waiting = busy && index === lastIndex && item.role === 'assistant' && !item.text;
    if (waiting) {
      body.className = 'typing-indicator';
      body.setAttribute('aria-label', 'Bella está processando');
      body.append(dot(), dot(), dot());
    } else {
      body.innerHTML = item.role === 'assistant' ? renderMarkdown(item.text) : escapeHtml(item.text).replace(/\n/g, '<br>');
    }
    bubble.append(who, body);
    messagesEl.appendChild(bubble);
  }
  messagesEl.scrollTop = messagesEl.scrollHeight;
}

function renderMarkdown(source) {
  const text = escapeHtml(source || '');
  const code = shieldCode(text);
  const math = extractMath(code.text);
  const html = renderMarkdownBlocks(math.text);
  return injectMath(restoreTokens(html, code.blocks, 'CODE'), math.blocks);
}

function shieldCode(text) {
  const blocks = [];
  const shielded = text.replace(/```[\s\S]*?```|`[^`\n]+`/g, (match) => {
    const token = `\uE000CODE${blocks.length}\uE001`;
    if (match.startsWith('```')) {
      const inner = match.replace(/^```(\w+)?\n?/, '').replace(/\n?```$/, '');
      const lang = (match.match(/^```(\w+)?/) || [])[1] || '';
      blocks.push(`<pre><code class="language-${lang}">${inner.replace(/\n$/, '')}</code></pre>`);
    } else {
      blocks.push(`<code>${match.slice(1, -1)}</code>`);
    }
    return token;
  });
  return { text: shielded, blocks };
}

function extractMath(text) {
  const blocks = [];
  const pattern = /\$\$([\s\S]+?)\$\$|\\\[([\s\S]+?)\\\]|\\\(([\s\S]+?)\\\)|(?<!\\)\$(?!\$)((?:\\.|[^$\n])+?)\$/g;
  const extracted = text.replace(pattern, (match, displayDollar, displayBracket, inlineParen, inlineDollar) => {
    const formula = (displayDollar ?? displayBracket ?? inlineParen ?? inlineDollar).trim();
    if (!formula) {
      return match;
    }
    const token = `\uE000MATH${blocks.length}\uE001`;
    blocks.push({
      formula,
      display: displayDollar != null || displayBracket != null
    });
    return token;
  });
  return { text: extracted, blocks };
}

function restoreTokens(text, blocks, kind) {
  return text.replace(new RegExp(`\\uE000${kind}(\\d+)\\uE001`, 'g'), (_, index) => blocks[Number(index)] || '');
}

function renderMarkdownBlocks(source) {
  const lines = source.split('\n');
  const parts = [];
  for (let index = 0; index < lines.length; ) {
    if (isTableStart(lines, index)) {
      const table = readTable(lines, index);
      parts.push(table.html);
      index = table.next;
      continue;
    }
    parts.push(renderMarkdownLine(lines[index]));
    index += 1;
  }
  return parts.join('').replace(/(?:<li>.*?<\/li>)+/g, (list) => `<ul>${list}</ul>`);
}

function renderMarkdownLine(line) {
  const trimmed = line.trim();
  if (/^\uE000(?:CODE|MATH)\d+\uE001$/.test(trimmed)) {
    return trimmed;
  }
  const heading = trimmed.match(/^(#{1,3})\s+(.+)$/);
  if (heading) {
    const level = heading[1].length;
    return `<h${level}>${inline(heading[2])}</h${level}>`;
  }
  const unordered = trimmed.match(/^[-*]\s+(.+)$/);
  if (unordered) {
    return `<li>${inline(unordered[1])}</li>`;
  }
  const ordered = trimmed.match(/^\d+\.\s+(.+)$/);
  if (ordered) {
    return `<li>${inline(ordered[1])}</li>`;
  }
  if (!trimmed) {
    return '';
  }
  return `<p>${inline(trimmed)}</p>`;
}

function isTableStart(lines, index) {
  if (index + 1 >= lines.length) {
    return false;
  }
  const header = lines[index].trim();
  const delimiter = lines[index + 1].trim();
  return header.includes('|') && isDelimiterRow(delimiter) && splitTableRow(header).length > 0;
}

function isDelimiterRow(line) {
  const cells = splitTableRow(line);
  return cells.length > 0 && cells.every((cell) => /^:?-+:?$/.test(cell));
}

function isTableRow(line) {
  const trimmed = line.trim();
  return Boolean(trimmed) && trimmed.includes('|') && !/^\uE000(?:CODE|MATH)\d+\uE001$/.test(trimmed);
}

function readTable(lines, start) {
  const header = splitTableRow(lines[start]);
  const aligns = splitTableRow(lines[start + 1]).map(alignmentOf);
  const rows = [];
  let index = start + 2;
  while (index < lines.length && isTableRow(lines[index]) && !isDelimiterRow(lines[index])) {
    rows.push(splitTableRow(lines[index]));
    index += 1;
  }
  const head = header.map((cell, column) => tableCell('th', cell, aligns[column])).join('');
  const body = rows.map((row) => {
    const cells = normalizeCells(row, header.length);
    return `<tr>${cells.map((cell, column) => tableCell('td', cell, aligns[column])).join('')}</tr>`;
  }).join('');
  return {
    html: `<div class="table-wrap"><table><thead><tr>${head}</tr></thead><tbody>${body}</tbody></table></div>`,
    next: index
  };
}

function splitTableRow(line) {
  let text = line.trim();
  if (text.startsWith('|')) {
    text = text.slice(1);
  }
  if (text.endsWith('|') && !text.endsWith('\\|')) {
    text = text.slice(0, -1);
  }
  const cells = [];
  let current = '';
  for (let index = 0; index < text.length; index += 1) {
    if (text[index] === '\\' && text[index + 1] === '|') {
      current += '|';
      index += 1;
      continue;
    }
    if (text[index] === '|') {
      cells.push(current.trim());
      current = '';
      continue;
    }
    current += text[index];
  }
  cells.push(current.trim());
  return cells;
}

function alignmentOf(cell) {
  const left = cell.startsWith(':');
  const right = cell.endsWith(':');
  if (left && right) {
    return 'center';
  }
  if (right) {
    return 'right';
  }
  if (left) {
    return 'left';
  }
  return '';
}

function normalizeCells(cells, count) {
  const next = cells.slice(0, count);
  while (next.length < count) {
    next.push('');
  }
  return next;
}

function tableCell(tag, text, align) {
  const className = align ? ` class="align-${align}"` : '';
  return `<${tag}${className}>${inline(text)}</${tag}>`;
}

function injectMath(html, blocks) {
  return html.replace(/\uE000MATH(\d+)\uE001/g, (_, index) => {
    const block = blocks[Number(index)];
    if (!block) {
      return '';
    }
    if (!globalThis.katex) {
      return escapeHtml(block.display ? `$$${block.formula}$$` : `$${block.formula}$`);
    }
    try {
      return globalThis.katex.renderToString(block.formula, {
        displayMode: block.display,
        throwOnError: false,
        trust: false
      });
    } catch {
      return escapeHtml(block.display ? `$$${block.formula}$$` : `$${block.formula}$`);
    }
  });
}

function inline(text) {
  const withMarkup = text
    .replace(/\*\*([^*]+)\*\*/g, '<strong>$1</strong>')
    .replace(/(^|[^\*])\*([^*\n]+)\*/g, '$1<em>$2</em>')
    .replace(/\[([^\]]+)\]\((?:&lt;)?(https?:\/\/[^)\s]+?)(?:&gt;)?\)/g, (_, label, href) => linkHtml(href, label));
  return autolink(withMarkup);
}

function autolink(text) {
  return text.replace(
    /(<a\b[^>]*>[\s\S]*?<\/a>)|&lt;(https?:\/\/(?:[^\s<&]|&amp;)+)&gt;|(https?:\/\/(?:[^\s<&]|&amp;)+)|(www\.(?:[^\s<&]|&amp;)+)/g,
    (match, anchor, angled, bare, www) => {
      if (anchor) {
        return anchor;
      }
      const raw = angled || bare || www;
      const hrefSource = stripUrlTrail(raw);
      if (!hrefSource) {
        return match;
      }
      const href = www && !angled && !bare ? `http://${hrefSource}` : hrefSource;
      return `${linkHtml(href, hrefSource)}${raw.slice(hrefSource.length)}`;
    }
  );
}

function stripUrlTrail(url) {
  return url.replace(/(?:[.,;:!?)]|&gt;)+$/g, '');
}

function linkHtml(href, label) {
  return `<a href="${href}" target="_blank" rel="noopener noreferrer">${label}</a>`;
}

function formatDate(value) {
  if (!value) {
    return '';
  }
  const date = new Date(value);
  if (Number.isNaN(date.getTime())) {
    return '';
  }
  return date.toLocaleString('pt-BR', {
    day: '2-digit',
    month: '2-digit',
    year: 'numeric',
    hour: '2-digit',
    minute: '2-digit'
  });
}

function dot() {
  const span = document.createElement('span');
  span.setAttribute('aria-hidden', 'true');
  return span;
}

function escapeHtml(value) {
  return String(value)
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;');
}
