---
layout: default
title: Home
nav_order: 1
---

# Orion Bellatrix

<div class="bella-hero">
<img src="{{ '/assets/images/logo.png' | relative_url }}" alt="Bella mascot" />
<p>Bella is the study companion of professor Rodrigo Prestes Machado, in the Sistemas para Internet program at IFRS, Porto Alegre campus. She helps you learn Construção de Páginas Web II, Programação para Web II, and Validação e Verificação de Sistemas, find official answers about the program, and book office hours. She guides the work. She does not hand over a finished solution.</p>
</div>

Open Bella at [https://bella.orion-services.dev](https://bella.orion-services.dev).

<div class="bella-cta" markdown="1">
  [Open Bella](https://bella.orion-services.dev){: .btn .btn-primary }
  [VS Code Marketplace](https://marketplace.visualstudio.com/items?itemName=orion-services.bella-vscode){: .btn }
  [Open VSX](https://open-vsx.org/extension/orion-services/bella-vscode){: .btn }
</div>

## Start in the place you already study

<div class="bella-channels">
<div class="bella-card">
<p><strong>Website</strong></p>
<p>Sign in, open a conversation, and study in the browser.</p>
</div>
<div class="bella-card">
<p><strong>VS Code</strong></p>
<p>Keep the chat beside your code. Attach the project or a selected excerpt when Bella needs to see it.</p>
</div>
<div class="bella-card">
<p><strong>Study with a plan</strong></p>
<p>On an exercise, Bella builds a plan with you and asks the next useful question.</p>
</div>
</div>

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

WhatsApp appears in this flow because the channel exists in the system. It is not in use right now.

## Study with a plan

When you bring an exercise, Bella does not skip to the answer. She helps you build a plan, one step at a time:

```mermaid
flowchart LR
  understand[Understand the problem]
  split[Break it into steps]
  testPlan[Plan how to test]
  follow[Follow the attempt]
  review[Evaluate the result]
  understand --> split
  split --> testPlan
  testPlan --> follow
  follow --> review
```

She asks what the problem wants, how you would split it, and how you will know a step works. If you get stuck, she gives a more concrete hint. The learning stays with you.

## See Bella in action

<div class="bella-shots">
  <figure>
    <img src="{{ '/screenshots/login.png' | relative_url }}" alt="Sign in to Bella" />
    <figcaption>Sign in and start a conversation</figcaption>
  </figure>
  <figure>
    <img src="{{ '/screenshots/conversations.png' | relative_url }}" alt="Saved conversations" />
    <figcaption>Come back to the same conversations</figcaption>
  </figure>
  <figure>
    <img src="{{ '/screenshots/chat.png' | relative_url }}" alt="Chat with Bella" />
    <figcaption>Ask, read, and keep studying</figcaption>
  </figure>
</div>

<figure class="bella-shot-wide">
  <img src="{{ '/screenshots/vscode-chat.png' | relative_url }}" alt="Bella chat in the VS Code secondary sidebar" />
  <figcaption>Chat with Bella in the VS Code sidebar</figcaption>
</figure>

## Why students use her

**Learning without shortcuts.** Ask for an explanation, the cause of an error, or practice. On graded work, she stays with the reasoning.

**Answers they can trust.** Retrieval-augmented generation (RAG) searches the professor's official course pages, [cpw2.rpmhub.dev](https://cpw2.rpmhub.dev), [pw2.rpmhub.dev](https://pw2.rpmhub.dev), and [vvs.rpmhub.dev](https://vvs.rpmhub.dev). Dates, workload, and rules come from the official program documents.

**Office hours in the same chat.** Book, look up, move, or cancel a Google Meet with the professor.

Bella runs as a course service for this program: a web app, a VS Code extension, and assistants that search the right course or program material for each question.

The [Features]({% link features/features.md %}) pages show each part of that experience.
