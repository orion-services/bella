const vscode = acquireVsCodeApi();
const messagesEl = document.getElementById('messages');
const composer = document.getElementById('composer');
const input = document.getElementById('prompt');
const sendButton = document.getElementById('send');
const loginButton = document.getElementById('login');
const toolbar = document.getElementById('toolbar');
const conversationList = document.getElementById('conversation-list');
const conversationTitle = document.getElementById('conversation-title');
const actions = document.getElementById('actions');
const showConversationsButton = document.getElementById('show-conversations');
const attachProjectButton = document.getElementById('attach-project');
const attachSelectionButton = document.getElementById('attach-selection');
const attachmentsEl = document.getElementById('attachments');
const newConversationButton = document.getElementById('new-conversation');
const logoutButton = document.getElementById('logout');

let busy = false;
let locale = 'pt-BR';
let strings = {
  attachProject: 'Anexar projeto',
  attachSelection: 'Adicionar à Bella',
  conversations: 'Conversas',
  newConversation: 'Nova conversa',
  logout: 'Sair',
  login: 'Entrar',
  placeholder: 'Pergunte à Bella. \\project anexa o projeto.',
  send: 'Enviar',
  yourConversations: 'Suas conversas',
  conversation: 'Conversa',
  noConversations: 'Nenhuma conversa ainda. Use Nova conversa para começar.',
  untitled: 'Sem título',
  emptyLoggedIn: 'Escreva uma pergunta. Use \\project para anexar o projeto aberto.',
  emptyLoggedOut: 'Entre para conversar com a Bella.',
  you: 'Você',
  processing: 'Bella está processando',
  like: 'Curtir resposta',
  liked: 'Resposta curtida',
  copy: 'Copiar resposta',
  copied: 'Resposta copiada',
  removeAttachment: 'Remover anexo',
  codeSelection: 'Código',
  terminalSelection: 'Terminal'
};

loginButton.addEventListener('click', () => vscode.postMessage({ type: 'login' }));
showConversationsButton.addEventListener('click', () => vscode.postMessage({ type: 'showConversations' }));
attachProjectButton.addEventListener('click', () => vscode.postMessage({ type: 'attachProject' }));
attachSelectionButton.addEventListener('click', () => vscode.postMessage({ type: 'attachSelection' }));
newConversationButton.addEventListener('click', () => vscode.postMessage({ type: 'newConversation' }));
logoutButton.addEventListener('click', () => vscode.postMessage({ type: 'logout' }));
sendButton.addEventListener('click', send);
input.addEventListener('keydown', (event) => {
  if (event.key === 'Enter' && !event.shiftKey) {
    event.preventDefault();
    send();
  }
});
input.addEventListener('paste', (event) => {
  const text = event.clipboardData ? event.clipboardData.getData('text/plain') : '';
  if (!text) {
    return;
  }
  event.preventDefault();
  vscode.postMessage({ type: 'pasteSelection', text });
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
  if (message.type === 'insertText') {
    insertComposerText(message.text || '');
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

function insertComposerText(text) {
  if (!text || input.disabled) {
    return;
  }
  const start = input.selectionStart ?? input.value.length;
  const end = input.selectionEnd ?? input.value.length;
  input.value = input.value.slice(0, start) + text + input.value.slice(end);
  const caret = start + text.length;
  input.selectionStart = caret;
  input.selectionEnd = caret;
  input.focus();
}

function render(state) {
  busy = Boolean(state.busy);
  applyLocale(state);
  const loggedIn = Boolean(state.loggedIn);
  const showingList = loggedIn && state.viewMode === 'list';
  loginButton.hidden = loggedIn;
  toolbar.hidden = !loggedIn;
  conversationList.hidden = !showingList;
  messagesEl.hidden = showingList;
  actions.hidden = !loggedIn;
  composer.hidden = !loggedIn || showingList;
  sendButton.disabled = busy;
  input.disabled = busy;
  showConversationsButton.disabled = busy;
  const attachments = state.attachments || [];
  const hasProject = attachments.some((item) => item.kind === 'project');
  const hasSelection = attachments.some((item) => item.kind !== 'project');
  attachProjectButton.disabled = busy || hasSelection;
  attachSelectionButton.disabled = busy || hasProject;
  newConversationButton.disabled = busy;
  logoutButton.disabled = busy;
  conversationTitle.textContent = showingList
    ? strings.yourConversations
    : conversationLabel(state);

  renderAttachments(state);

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

function applyLocale(state) {
  if (state.locale) {
    locale = state.locale;
    document.documentElement.lang = locale;
  }
  if (state.strings) {
    strings = { ...strings, ...state.strings };
  }
  attachProjectButton.textContent = strings.attachProject;
  attachSelectionButton.textContent = strings.attachSelection;
  showConversationsButton.textContent = strings.conversations;
  newConversationButton.textContent = strings.newConversation;
  logoutButton.textContent = strings.logout;
  loginButton.textContent = strings.login;
  sendButton.textContent = strings.send;
  input.placeholder = strings.placeholder;
}

function renderAttachments(state) {
  const attachments = state.attachments || [];
  attachmentsEl.replaceChildren();
  attachmentsEl.hidden = attachments.length === 0 || state.viewMode === 'list' || !state.loggedIn;
  for (const attachment of attachments) {
    const chip = document.createElement('span');
    chip.className = 'attachment-chip';
    const label = document.createElement('span');
    label.textContent = attachment.label;
    const remove = document.createElement('button');
    remove.type = 'button';
    remove.className = 'attachment-remove';
    remove.setAttribute('aria-label', strings.removeAttachment);
    remove.textContent = '×';
    remove.disabled = busy;
    remove.addEventListener('click', () => {
      vscode.postMessage({ type: 'removeAttachment', kind: attachment.kind });
    });
    chip.append(label, remove);
    attachmentsEl.appendChild(chip);
  }
}

function conversationLabel(state) {
  const current = (state.conversations || []).find((item) => item.id === state.activeConversationId);
  return current?.title || strings.conversation;
}

function renderConversations(state) {
  conversationList.replaceChildren();
  const conversations = state.conversations || [];
  if (conversations.length === 0) {
    const empty = document.createElement('div');
    empty.className = 'empty';
    empty.textContent = strings.noConversations;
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
    title.textContent = conversation.title || strings.untitled;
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
      ? strings.emptyLoggedIn
      : strings.emptyLoggedOut;
    messagesEl.appendChild(empty);
    return;
  }

  const lastIndex = state.messages.length - 1;
  for (const [index, item] of state.messages.entries()) {
    const bubble = document.createElement('article');
    bubble.className = `bubble ${item.role}`;
    const who = document.createElement('span');
    who.className = 'who';
    who.textContent = item.role === 'user' ? strings.you : 'Bella';
    const body = document.createElement('div');
    const waiting = busy && index === lastIndex && item.role === 'assistant' && !item.text;
    if (waiting) {
      body.className = 'typing-indicator';
      body.setAttribute('aria-label', strings.processing);
      body.append(dot(), dot(), dot());
    } else {
      body.innerHTML = item.role === 'assistant' ? renderMarkdown(item.text) : escapeHtml(item.text).replace(/\n/g, '<br>');
    }
    bubble.append(who, body);
    if (canShowActions(item, index, lastIndex)) {
      bubble.appendChild(actionBar(item));
    }
    messagesEl.appendChild(bubble);
  }
  messagesEl.scrollTop = messagesEl.scrollHeight;
}

function canShowActions(item, index, lastIndex) {
  if (item.role !== 'assistant' || !item.text) {
    return false;
  }
  return !(busy && index === lastIndex);
}

function actionBar(item) {
  const actions = document.createElement('div');
  actions.className = 'message-actions';
  const sequence = item.sequence;
  actions.append(
    actionButton({
      label: item.liked ? strings.liked : strings.like,
      pressed: Boolean(item.liked),
      disabled: Boolean(item.liked),
      icon: item.liked ? likedIcon() : likeIcon(),
      onClick: () => vscode.postMessage({ type: 'like', sequence })
    }),
    actionButton({
      label: item.copied ? strings.copied : strings.copy,
      pressed: Boolean(item.copied),
      disabled: false,
      icon: item.copied ? copiedIcon() : copyIcon(),
      onClick: () => vscode.postMessage({ type: 'copy', sequence })
    })
  );
  return actions;
}

function actionButton({ label, pressed, disabled, icon, onClick }) {
  const button = document.createElement('button');
  button.type = 'button';
  button.className = 'icon-button';
  button.setAttribute('aria-label', label);
  button.setAttribute('aria-pressed', pressed ? 'true' : 'false');
  button.disabled = disabled;
  button.appendChild(icon);
  button.addEventListener('click', onClick);
  return button;
}

function likeIcon() {
  return svgIcon('M2 21h4V9H2v12zm20-11c0-1.1-.9-2-2-2h-6.31l.95-4.57.03-.32c0-.41-.17-.79-.44-1.06L13.17 1 6.59 7.59C6.22 7.95 6 8.45 6 9v10c0 1.1.9 2 2 2h9c.83 0 1.54-.5 1.84-1.22l3.02-7.05c.09-.23.14-.47.14-.73v-2z');
}

function likedIcon() {
  return svgIcon('M2 21h4V9H2v12zm20-11c0-1.1-.9-2-2-2h-6.31l.95-4.57.03-.32c0-.41-.17-.79-.44-1.06L13.17 1 6.59 7.59C6.22 7.95 6 8.45 6 9v10c0 1.1.9 2 2 2h9c.83 0 1.54-.5 1.84-1.22l3.02-7.05c.09-.23.14-.47.14-.73v-2z', true);
}

function copyIcon() {
  return svgIcon('M16 1H4c-1.1 0-2 .9-2 2v14h2V3h12V1zm3 4H8c-1.1 0-2 .9-2 2v14c0 1.1.9 2 2 2h11c1.1 0 2-.9 2-2V7c0-1.1-.9-2-2-2zm0 16H8V7h11v14z');
}

function copiedIcon() {
  return svgIcon('M9 16.17 4.83 12l-1.42 1.41L9 19 21 7l-1.41-1.41z');
}

function svgIcon(path, filled) {
  const svg = document.createElementNS('http://www.w3.org/2000/svg', 'svg');
  svg.setAttribute('viewBox', '0 0 24 24');
  svg.setAttribute('width', '16');
  svg.setAttribute('height', '16');
  svg.setAttribute('aria-hidden', 'true');
  const shape = document.createElementNS('http://www.w3.org/2000/svg', 'path');
  shape.setAttribute('d', path);
  shape.setAttribute('fill', filled ? 'currentColor' : 'currentColor');
  svg.appendChild(shape);
  return svg;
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
  return date.toLocaleString(locale, {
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
