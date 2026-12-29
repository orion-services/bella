---
layout: default
title: Authentication
parent: Features
nav_order: 5
---

# Authentication

Sign-in is delegated to [Orion Users](https://github.com/orion-services/users), the identity service used across Orion Services. Bella does not store passwords and does not issue tokens. She validates the RSA JWT that Orion Users already signed.

The student app offers:

- email and password
- Google sign-in
- two-factor authentication (TOTP)

Registration, email confirmation, and password recovery also go through Orion Users. In local development that service runs beside Bella, by default at <http://localhost:8082>.

## Where the token is required

Web conversation and chat endpoints under `/bella` require a valid JWT with the user identity Orion Users puts in the token. If the token is missing or cannot be resolved, Bella responds with `401`.

These entry points stay public:

- `POST /bella/chat`, the phone channel used by WhatsApp
- `GET` and `POST /webhook/whatsapp`, Meta's verification and message webhook

The Vue routes for login, registration, password recovery, and two-factor settings call Orion Users directly. After a successful sign-in, the app keeps the token and sends it on later Bella requests.

The VS Code extension signs in with email and password, and with the two-factor code when the account requires it. It stores the JWT in the editor secret storage. If Bella answers `401`, the extension asks the student to sign in again. Registration, Google sign-in, and password recovery stay on the website.
