# Bella

Bella is the virtual assistant of professor Rodrigo Prestes Machado, in the Sistemas para Internet program at IFRS, Porto Alegre campus. This extension opens her chat in the Visual Studio Code sidebar, so students can study without leaving the editor.

She currently covers Construção de Páginas Web II, Programação para Web II, and Validação e Verificação de Sistemas. She explains concepts and helps students reason through errors. For graded work, she guides the reasoning and does not hand over a finished solution.

The chat, commands, and settings follow the editor language: Portuguese, English, or Spanish.

![Bella chat in the VS Code secondary sidebar](media/screenshots/chat.png)

## Features

- Chat in the secondary sidebar, with streamed Markdown replies, tables, links, and LaTeX
- Sign-in with [Orion Users](https://github.com/orion-services/users): email, password, and a six-digit code when the account uses two-factor authentication
- The same conversations shown on the Bella website, with like and copy on each reply
- Optional project attach: when Bella needs to see the code, send `\project` or use **Attach project**, which adds a chip inside the message box
- Optional selection attach: select code or terminal text and use **Add to Bella**, the same gesture as attaching a selection in Cursor

## Requirements

- Visual Studio Code 1.106 or newer
- A Bella account created on the website. Registration, Google sign-in, and password recovery stay on the website
- Access to the Bella API and to Orion Users. The extension defaults to a local development server. Point the settings below at the course server when that server is available

## Install

Search for **Bella** by publisher **orion-services** in the Extensions view, on the [Visual Studio Marketplace](https://marketplace.visualstudio.com/items?itemName=orion-services.bella-vscode), or on [Open VSX](https://open-vsx.org).

To install a packaged `.vsix` during development:

1. Build or obtain `bella-vscode-0.1.0.vsix`.
2. In VS Code, open the Command Palette and run **Extensions: Install from VSIX...**.
3. Reload the window if asked.

## Getting started

1. Open the Bella view on the secondary sidebar.
2. Choose **Sign in** and enter the account email and password. If the account requires two-factor authentication, enter the six-digit code.
3. Open an existing conversation or start a new one.
4. Type a question and send it.

After a reply, use the like and copy buttons on the assistant message. **Conversations** lists the saved conversations. **New conversation** starts a fresh one. **Sign out** clears the stored session.

## Commands

| Command | What it does |
| --- | --- |
| **Bella: Sign in** | Opens the email and password prompts |
| **Bella: Sign out** | Clears the stored session |
| **Bella: Ask** | Focuses the chat box |
| **Bella: New conversation** | Starts a fresh conversation |
| **Bella: Attach project** | Adds the open folder as a chip in the message box |
| **Add to Bella** | Attaches the current editor selection, the current terminal selection, or both |

## Attach the open project

When Bella needs to see the code, she asks the student to send `\project`. **Attach project** in the chat, and **Bella: Attach project**, add the open folder as a chip inside the message box, the same way **Add to Bella** attaches a selection. Sending the next question reads the open folder and attaches a snapshot on that turn only. Typing `\project` still attaches the project on that turn. The stored conversation keeps the chip label and the typed prompt, not the project files.

The snapshot includes text files used in the three courses, including `.tex`, unsaved editor buffers, and the active file path. It skips `.git`, `node_modules`, `target`, `dist`, `build`, binaries, and secret files such as `.env`. Large projects are truncated.

Open the project folder before using `\project`. The extension reads the first workspace folder.

A turn can carry the project or a selection, not both. Remove the chip before attaching the other kind.

## Attach a selection

Select a code excerpt or a terminal excerpt, then add it to the chat. The chips inside the message box show what will be sent with the next question. The selection is used on that turn only. The stored conversation keeps the chip label and the typed prompt, not the selected text.

- In the chat, **Add to Bella** is the link in the actions row. Select editor or terminal text, then click it.
- Selecting text in the editor or in the terminal shows **Add to Bella** in the editor or terminal title bar, and on the status bar, on macOS, Windows, and Linux. Right-click still offers the same command. On Windows, use Shift+right-click to open the terminal context menu.
- Copy the excerpt with `⌘C` / `Ctrl+C` and paste it into Bella's message box with `⌘V` / `Ctrl+V`. If the clipboard matches the current editor or terminal selection, the paste becomes a chip. Any other paste stays as text.
- `⌘⌥A` on macOS or `Ctrl+Alt+A` on Windows and Linux attaches the current selection.
- In the chat, **Add to Bella** attaches the current editor selection, the current terminal selection, or both.

Each excerpt is truncated at 20,000 characters.

## Settings

| Setting | Default | Purpose |
| --- | --- | --- |
| `bella.apiUrl` | `http://localhost:8080` | Bella API URL |
| `bella.orionUsersUrl` | `http://localhost:8082` | Orion Users URL |

These defaults match local development. They do not point at a public course server yet. When that server is available, set both URLs in Settings. In production, Orion Users is typically served under the same host as Bella, at `/orion-users`.

## Privacy

- The Orion Users JWT is stored in VS Code secret storage and sent on later Bella requests.
- Chat messages, conversation history, likes, and copies go to the Bella API configured in `bella.apiUrl`.
- `\project` sends a snapshot of text files from the open folder to that same API. The snapshot is used for that turn. The stored conversation keeps the chip label and the typed prompt, not the project files.
- An attached code or terminal selection is sent on that same API field for that turn only. The stored conversation keeps the chip label and the typed prompt, not the selected text.
- To read a terminal selection, the extension copies the selected terminal text and then restores the previous clipboard contents.
- The extension does not collect telemetry.

## Limitations

- The extension does not register accounts, offer Google sign-in, or recover passwords.
- `\project` uses the first workspace folder only.
- Large snapshots are truncated: at most 80 files, 40,000 characters per file, and 120,000 characters in total.
- A selected excerpt is truncated at 20,000 characters. Terminal selection needs an active terminal with text selected.

## Development

1. Start Bella (`./mvnw quarkus:dev`) and Orion Users.
2. In `vscode/`, run `npm install` and `npm run compile`.
3. Open the `vscode` folder and launch the Extension Development Host.
4. If needed, set `bella.apiUrl` and `bella.orionUsersUrl`.

To package a `.vsix` without publishing:

```shell
npm install
npm run package
```

The same package can be built on macOS, Windows, or Linux and published to the Visual Studio Marketplace and to Open VSX. Publication needs the `orion-services` publisher, store tokens, and a public course server URL.

## License

Apache License 2.0. See [LICENSE](LICENSE).
