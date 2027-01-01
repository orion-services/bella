# Bella for Visual Studio Code

`orion-services.bella-vscode` is a Visual Studio Code extension that talks to the Bella HTTP API. It opens a chat webview in the secondary sidebar, authenticates against Orion Users, and reuses the same conversations as the Bella website.

The extension targets VS Code `^1.106.0`. The UI follows `vscode.env.language`: Portuguese, English, or Spanish. The store listing is in English.

![Bella chat in the VS Code secondary sidebar](https://raw.githubusercontent.com/orion-services/bella/Scaffolding/vscode/media/screenshots/chat.png)

## Runtime

On activation the extension registers the webview view `bella.chat` and the commands below. The webview renders Markdown, tables, links, and LaTeX with the bundled KaTeX assets. The extension host owns authentication, conversation state, and HTTP calls. The webview only posts UI events.

A chat turn is a `POST` to `/bella/chatbot` with `Accept: text/event-stream`. The response is a text stream. The extension appends each chunk to the assistant message as it arrives. The request body includes `source: "VSCODE"`. When the student attaches the open project, the body also includes `workspaceContext` and, when available, `activeFile`. A selected excerpt is sent in the same `workspaceContext` field for that turn only.

Project attach and selection attach are mutually exclusive on one turn.

## Authentication

Sign-in uses Orion Users, not a VS Code account.

1. The extension opens `{orionUsersUrl}/oauth/authorize` in the browser with PKCE (`S256`), client `bella-vscode`, and redirect `vscode://orion-services.bella-vscode/callback`.
2. The student signs in on that page, including the six-digit code when the account requires it.
3. The extension exchanges the returned code at `POST {orionUsersUrl}/oauth/token`.
4. The access token, the refresh token, and the user record are stored with `ExtensionContext.secrets` under `bella.jwt`, `bella.refresh`, and `bella.user`.
5. Later Bella requests send `Authorization: Bearer <jwt>`. The access token lasts 15 minutes. The extension renews it with `POST {orionUsersUrl}/users/refresh`.

A `401` from the Bella API tries that refresh once. If the refresh fails, the extension clears the local session and asks the student to sign in again. Sign-out calls `POST {orionUsersUrl}/users/logout`. Registration, email confirmation, and password recovery stay on the website. The extension does not implement those flows.

The user id sent to Bella is the Orion Users `hash` when present, otherwise the email.

## Bella API

All calls use `bella.apiUrl`. Conversation JSON uses `id`, `title`, `startedAt`, and messages with `type` `USER` or `AGENT`, plus `message`, `copied`, and `liked`.

| Method | Path | Purpose |
| --- | --- | --- |
| `GET` | `/bella/users/{userId}/conversations` | List conversations |
| `POST` | `/bella/users/{userId}/conversations` | Create a conversation. Body: `{ "title": "..." }` |
| `GET` | `/bella/memory?userId=&conversationId=` | Load message history. `404` means an empty conversation |
| `POST` | `/bella/chatbot` | Stream a reply |
| `PATCH` | `/bella/conversations/{conversationId}/messages/{sequence}/copied` | Mark a reply as copied |
| `PATCH` | `/bella/conversations/{conversationId}/messages/{sequence}/liked` | Mark a reply as liked |

`POST /bella/chatbot` body:

```json
{
  "conversationId": "…",
  "prompt": "…",
  "source": "VSCODE",
  "workspaceContext": "…",
  "activeFile": "src/App.vue"
}
```

`workspaceContext` and `activeFile` are omitted when the turn has no attachment. The stored conversation keeps the chip label and the typed prompt, not the project files or the selected text.

## Project snapshot

`\project`, **Attach project**, and **Bella: Attach project** read the first workspace folder. The snapshot is collected when the next question is sent.

Included files match:

```text
**/*.{js,ts,jsx,tsx,vue,html,css,scss,java,xml,properties,json,md,sql,yml,yaml,txt,tex}
```

The collector skips `.git`, `node_modules`, `target`, `dist`, `build`, `coverage`, `.idea`, `.vscode`, binary files, and secret names such as `.env`, `credentials.json`, and keystores. Unsaved editor buffers replace the file on disk. Each file is written as `--- relative/path ---` followed by its text.

Limits:

- 80 files
- 40,000 characters per file
- 120,000 characters in total

If a limit is hit, the snapshot ends with a truncation marker.

## Selection

**Add to Bella** attaches the current editor selection, the current terminal selection, or both. The same action is available from the editor title bar, the terminal title bar, the status bar, the editor context menu, and the terminal context menu. `⌘⌥A` on macOS and `Ctrl+Alt+A` on Windows and Linux attach the current selection.

A paste into the message box becomes a chip only when the clipboard text matches the current editor or terminal selection. Any other paste stays plain text.

Each excerpt is truncated at 20,000 characters. Reading a terminal selection copies the selected terminal text and then restores the previous clipboard contents.

## Commands

| Command | Behavior |
| --- | --- |
| `bella.login` | Prompts for email and password, then the 2FA code when required |
| `bella.logout` | Deletes the stored JWT, user, and conversation id |
| `bella.ask` | Focuses the chat input |
| `bella.newConversation` | Creates a conversation and opens it |
| `bella.attachProject` | Adds the project chip to the next turn |
| `bella.attachSelection` | Attaches the editor selection |
| `bella.attachTerminalSelection` | Attaches the terminal selection |
| `bella.attachCurrentSelection` | Attaches the editor selection, the terminal selection, or both |

## Settings

| Setting | Default | Purpose |
| --- | --- | --- |
| `bella.apiUrl` | `https://bella.orion-services.dev` | Bella API base URL |
| `bella.orionUsersUrl` | `https://bella.orion-services.dev/orion-users` | Orion Users base URL |

For a local server, set `bella.apiUrl` to `http://localhost:8080` and `bella.orionUsersUrl` to `http://localhost:8082`.

## Install

Search for **Bella** by publisher **orion-services** in the Extensions view, on the [Visual Studio Marketplace](https://marketplace.visualstudio.com/items?itemName=orion-services.bella-vscode), or on [Open VSX](https://open-vsx.org/extension/orion-services/bella-vscode).

To install a local package:

1. Build `bella-vscode-0.1.2.vsix`.
2. Run **Extensions: Install from VSIX...**.
3. Reload the window if asked.

The student needs a Bella account created on [bella.orion-services.dev](https://bella.orion-services.dev). After install, open the Bella view, sign in, and send a question.

## Privacy

- The JWT stays in VS Code secret storage and is sent only to the configured Bella API.
- Messages, history, likes, and copies go to `bella.apiUrl`.
- A project snapshot or a selection is sent only on the turn that uses it.
- The extension does not collect telemetry.

## Development

Requirements: Node.js, and a running Bella server with Orion Users if the extension should talk to localhost.

```shell
cd vscode
npm install
npm run compile
```

Open the `vscode` folder and launch the Extension Development Host. `npm run compile` runs `tsc` and copies KaTeX into `media/katex`.

Package without publishing:

```shell
npm run package
```

`npm run package` builds the VSIX, rewrites README image URLs to the `Scaffolding` branch, and writes the store links for Homepage, Repository, and Bugs. Publication to the Marketplace and Open VSX uses the `orion-services` publisher tokens.

## License

Apache License 2.0. See [LICENSE](LICENSE).
