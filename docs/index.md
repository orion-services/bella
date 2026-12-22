---
layout: default
title: Home
nav_order: 1
---

# Orion Bellatrix

Orion Bellatrix (Bella) is the virtual assistant of professor Rodrigo Prestes Machado, in the Sistemas para Internet program at IFRS, Porto Alegre campus. She currently covers Construção de Páginas Web II, Programação para Web II, and Validação e Verificação de Sistemas.

Students talk to her on the website, on WhatsApp, or in Visual Studio Code. A classifier reads each message and routes it to the right assistant: a programming tutor, or a document assistant that answers from official program documents and the professor's public pages.

In the same chat, students can study the three courses, ask about the program and the professor, and book an online meeting with the professor.

## Purpose

Bella is a study chatbot that helps students learn programming and find their way through the program. She helps them understand the material, not skip it, and she gives reliable answers about how the program works.

**Learning without shortcuts.** While studying, students can ask Bella to explain a concept, find the cause of an error, or suggest practice. For graded work, she guides the reasoning but never hands over a finished solution, so the learning stays with the student.

**Answers they can trust.** In the same conversation, students can ask about dates, workload, and rules. These answers come only from official program documents, so students don't have to guess or rely on word of mouth.

## How it works

```mermaid
flowchart LR
  student[Student]
  web[Website]
  whatsapp[WhatsApp]
  vscode[VS Code]
  router[Classifier]
  teacher[Programming tutor]
  admin[Course assistant]
  student --> web
  student --> whatsapp
  student --> vscode
  web --> router
  whatsapp --> router
  vscode --> router
  router --> teacher
  router --> admin
```

The website is a Vue 3 app with Vuetify. Sign-in uses [Orion Users](https://github.com/orion-services/users), with email and password, Google, and two-factor authentication. The server is Quarkus. Bella checks the Orion Users JWT; she does not issue tokens.

<p align="center">
  <img src="{{ '/screenshots/login.png' | relative_url }}" width="220" alt="Sign in" />
  <img src="{{ '/screenshots/conversations.png' | relative_url }}" width="220" alt="Conversations" />
  <img src="{{ '/screenshots/chat.png' | relative_url }}" width="220" alt="Chat" />
</p>

## Technology stack

- **Java 25** and **Quarkus**, with an optional GraalVM native image
- **Vue 3**, Vuetify, and Vite for the student app
- A Visual Studio Code extension with a chat in the editor sidebar
- **PostgreSQL** with pgvector for retrieval, and **Redis** for the recent conversation window
- OpenAI for chat (`gpt-6-luna` for the teacher and the other services; the teacher uses the default chat model and the other services use the named `simple` model) and embeddings (`text-embedding-3-small`)
- WhatsApp Cloud API, with Whisper for voice notes
- Google Calendar, through an MCP server, for office hours

## Features

The [Features]({% link features/features.md %}) section describes each capability: the programming tutor, the administrative assistant, the web chat, VS Code, WhatsApp, authentication, and scheduling.
