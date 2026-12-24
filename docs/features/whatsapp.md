---
layout: default
title: WhatsApp
parent: Features
nav_order: 4
---

# WhatsApp

Students can talk to the same tutors on WhatsApp by text or by audio. A voice note is transcribed and then takes the same path as a text message: the classifier chooses the programming tutor or the administrative assistant, retrieval runs on one corpus, and the reply is sent back to the chat.

## Cloud API webhook

Bella receives events from the Meta WhatsApp Cloud API at `/webhook/whatsapp`.

- `GET /webhook/whatsapp` answers Meta's verification challenge.
- `POST /webhook/whatsapp` receives incoming messages.

Text messages are answered directly. Voice notes are downloaded and transcribed with the OpenAI Whisper API (`/audio/transcriptions`), then treated as text. Transcription is skipped when the OpenAI key used for WhatsApp audio is not configured.

## Phone channel

`POST /bella/chat` is the phone entry point used by the WhatsApp flow. It accepts a Brazilian phone number and does not require an Orion Users JWT. The web chat does: see [Web chat]({% link features/web-chat.md %}).

Office hours booked from WhatsApp follow the same calendar rules as the website. The phone number identifies the student across conversations. When the account has no email, there is no calendar invitation. On the website, the invitation goes to the signed-in account email. See [Scheduling]({% link features/scheduling.md %}).
