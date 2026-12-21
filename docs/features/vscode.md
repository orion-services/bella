---
layout: default
title: VS Code
parent: Features
nav_order: 4
---

# VS Code

Students can talk to Bella from Visual Studio Code. The extension opens a chat on the secondary sidebar, with a message box, a send button, and rendered replies. Sign-in still uses the editor input boxes. It does not open the website.

## Sign-in

Sign-in uses [Orion Users]({% link features/authentication.md %}), with email and password. If the account requires two-factor authentication, the extension asks for the six-digit code. The JWT is stored in VS Code secret storage and sent on later Bella requests.

If a request returns `401`, the extension clears the token and asks the student to sign in again.

Registration, Google sign-in, and password recovery stay on the website.

## Conversation

After sign-in, **Conversas** lists the student's conversations, the same ones shown on the website. The student can open one of them or start a new conversation. The chat then shows that conversation's history.

The student types in the chat box and sends the message. Bella's reply streams into the panel as Markdown, including tables, links, and LaTeX formulas such as `$E = mc^2$`. A `Fonte:` URL becomes a link, as on the website. A normal message sends only the typed text.

When Bella needs to see the code, she asks the student to send `\project`. **Bella: Attach project** puts `\project` in the chat box. Sending that message reads the open folder and attaches the snapshot on that turn only. The stored conversation keeps the typed prompt, not the project files.

The snapshot includes text files from the three courses, including `.tex`, unsaved editor buffers, and the active file path. It skips `.git`, `node_modules`, `target`, `dist`, `build`, binaries, and secret files. Large projects are truncated.

## Development

1. Start Bella (`./mvnw quarkus:dev`) and Orion Users.
2. In `vscode/`, run `npm install` and `npm run compile`.
3. Open the `vscode` folder and launch the Extension Development Host.
4. If needed, set `bella.apiUrl` and `bella.orionUsersUrl`. The defaults are `http://localhost:8080` and `http://localhost:8082`.
