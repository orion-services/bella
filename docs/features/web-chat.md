---
layout: default
title: Web chat
parent: Features
nav_order: 3
---

# Web chat

The website is a Vue 3 single-page app with Vuetify. Quarkus builds it on startup and serves it. In development it is at <http://localhost:8080>. For frontend work, Vite can serve the same UI at <http://localhost:5173> and proxy API calls to port 8080.

Sign-in, registration, password recovery, and two-factor settings are handled by [Orion Users]({% link features/authentication.md %}). After sign-in, the student opens a conversation and talks to Bella.

## Conversations

Each signed-in student has their own conversations. From the app they can:

- create a conversation
- list their conversations
- open one
- rename it
- hide it
- mark an assistant message as copied or liked

These calls live under `/bella` and require a valid Orion Users JWT. The user id in the path is ignored for authorization; Bella resolves the user from the token.

| Method | Path | Role |
| --- | --- | --- |
| `POST` | `/bella/users/{userId}/conversations` | Create |
| `GET` | `/bella/users/{userId}/conversations` | List |
| `GET` | `/bella/conversations/{id}` | Open |
| `PATCH` | `/bella/conversations/{id}` | Rename |
| `DELETE` | `/bella/conversations/{id}` | Hide |
| `PATCH` | `/bella/conversations/{id}/messages/{sequence}/copied` | Mark copied |
| `PATCH` | `/bella/conversations/{id}/messages/{sequence}/liked` | Mark liked |

## Streaming replies

`POST /bella/chatbot` sends the student's message and streams the reply as server-sent events. The same classifier used on WhatsApp chooses the programming tutor or the administrative assistant, then searches only the matching corpus.

The website sends `conversationId` and `prompt`. The VS Code extension may also send `workspaceContext` and `activeFile` when the student attaches the open project with `\project` or a code or terminal excerpt. Those fields are optional. The website stores the typed prompt. The VS Code extension stores the chip label together with the typed prompt. Bella does not store the project files or the selected text.

`GET /bella/memory` returns the conversation history.

Recent turns are kept in Redis (a window of about 20 messages) so the assistants can follow the thread. The conversation itself is stored in PostgreSQL.
