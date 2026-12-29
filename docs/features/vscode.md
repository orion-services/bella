---
layout: default
title: VS Code
parent: Features
nav_order: 4
---

# VS Code

Students can talk to Bella from Visual Studio Code. The extension opens a chat on the secondary sidebar, with a message box, a send button, and rendered replies. Sign-in still uses the editor input boxes. It does not open the website.

The chat, commands, and settings follow the editor language: Portuguese, English, or Spanish.

<p align="center">
  <img src="{{ '/screenshots/vscode-chat.png' | relative_url }}" width="720" alt="Bella chat in the VS Code secondary sidebar" />
</p>

The extension sources live in [`vscode/`](https://github.com/orion-services/bella/tree/main/vscode). The store README is [`vscode/README.md`](https://github.com/orion-services/bella/blob/main/vscode/README.md).

## Install

Search for **Bella** by publisher **orion-services** in the Extensions view, on the [Visual Studio Marketplace](https://marketplace.visualstudio.com/items?itemName=orion-services.bella-vscode), or on [Open VSX](https://open-vsx.org).

To install a packaged `.vsix` during development:

1. In `vscode/`, run `npm install` and `npm run package`.
2. In VS Code, open the Command Palette and run **Extensions: Install from VSIX...**.
3. Select `bella-vscode-0.1.0.vsix`.

The extension needs a Bella account created on the website. It defaults to `http://localhost:8080` and `http://localhost:8082`. Point `bella.apiUrl` and `bella.orionUsersUrl` at the course server when that server is available.

## Sign-in

Sign-in uses [Orion Users]({% link features/authentication.md %}), with email and password. If the account requires two-factor authentication, the extension asks for the six-digit code. The JWT is stored in VS Code secret storage and sent on later Bella requests.

If a request returns `401`, the extension clears the token and asks the student to sign in again.

Registration, Google sign-in, and password recovery stay on the website.

## Conversation

After sign-in, **Conversations** lists the student's conversations, the same ones shown on the website. The student can open one of them or start a new conversation. The chat then shows that conversation's history.

The student types in the chat box and sends the message. Bella's reply streams into the panel as Markdown, including tables, links, and LaTeX formulas such as `$E = mc^2$`. A `Fonte:` URL becomes a link, as on the website. A normal message sends only the typed text. Each assistant reply has like and copy buttons, the same actions as on the website.

**Bella: Ask** focuses the chat box. **Bella: New conversation** starts a fresh conversation. **Bella: Sign out** clears the stored session.

When Bella needs to see the code, she asks the student to send `\project`. **Attach project** in the chat adds the open folder as a chip inside the message box, the same way **Add to Bella** attaches a selection. Sending the next question reads the open folder and attaches the snapshot on that turn only. Typing `\project` still attaches the project on that turn. The stored conversation keeps the chip label and the typed prompt, not the project files.

The snapshot includes text files from the three courses, including `.tex`, unsaved editor buffers, and the active file path. It skips `.git`, `node_modules`, `target`, `dist`, `build`, binaries, and secret files. Large projects are truncated: at most 80 files, 40,000 characters per file, and 120,000 characters in total. The extension reads the first workspace folder.

A turn can carry the project or a selection, not both. Remove the chip before attaching the other kind.

## Attach a selection

The student can select a code excerpt or a terminal excerpt and add it to the chat, in the same spirit as Cursor's **Add to Chat**. The chips inside the message box show what will go with the next question. The selection is sent on that turn only. The stored conversation keeps the chip label and the typed prompt.

In the chat, **Add to Bella** stays in the actions row. Selecting text in the editor or in the terminal shows **Add to Bella** in the editor or terminal title bar, and on the status bar, on macOS, Windows, and Linux. Right-click still offers the same command. Copying the excerpt and pasting it into Bella's message box also creates the chip when the clipboard matches the current selection. `⌘⌥A` / `Ctrl+Alt+A` attaches the current selection.

A selected excerpt is truncated at 20,000 characters.

## Settings

| Setting | Default | Purpose |
| --- | --- | --- |
| `bella.apiUrl` | `http://localhost:8080` | Bella API URL |
| `bella.orionUsersUrl` | `http://localhost:8082` | Orion Users URL |

These defaults match local development. In production, Orion Users is typically served under the same host as Bella, at `/orion-users`.

## Privacy

The JWT stays in VS Code secret storage. Chat traffic goes to the configured Bella API. `\project` sends a text snapshot of the open folder for that turn only. An attached code or terminal selection is sent on that same turn. The stored conversation keeps the chip label and the typed prompt, not the project files or the selected text. To read a terminal selection, the extension copies the selected terminal text and restores the previous clipboard contents. The extension does not collect telemetry.

## Development

1. Start Bella (`./mvnw quarkus:dev`) and Orion Users.
2. In `vscode/`, run `npm install` and `npm run compile`.
3. Open the `vscode` folder and launch the Extension Development Host.
4. If needed, set `bella.apiUrl` and `bella.orionUsersUrl`. The defaults are `http://localhost:8080` and `http://localhost:8082`.

## Packaging

Publication needs the `orion-services` publisher on the Visual Studio Marketplace and Open VSX, store tokens, and a public course server URL.

1. Create the publisher `orion-services` on the [Marketplace](https://marketplace.visualstudio.com/manage) and the same namespace on [Open VSX](https://open-vsx.org).
2. Create a Marketplace personal access token and an Open VSX token.
3. After the public URLs exist, update the default `bella.apiUrl` and `bella.orionUsersUrl` values, and the matching text in the README, the settings descriptions, and this page.
4. In `vscode/`, run `npm install` and `npm run package`.
5. Install the generated `.vsix` locally and check sign-in, chat, `\project`, selection attach, like, copy, and the URL settings.
6. Publish `orion-services.bella-vscode` to the Marketplace and to Open VSX.
