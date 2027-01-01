# Change Log

This file covers the Bella server, the website, WhatsApp, and the documentation. The VS Code extension has its own log in [`vscode/CHANGELOG.md`](vscode/CHANGELOG.md). Both start at 0.1.0.

## 0.1.2

### Server

- Build Orion Users from the 0.0.9 commit `fb50408`, which keeps the VS Code login form under `/orion-users` and updates the confirmation and login pages
- Publish the server, including the WhatsApp adapter, as 0.1.2

### Web

- Show a landing page at `/` with what Bella is and links to sign in, register, and the documentation
- Use the same password rules on sign-in and registration
- Show a not-found page for unknown addresses
- Give each page its own browser title
- Add a language switch in the header for Portuguese, English, and Spanish
- Update the empty-chat suggestions to promise, reactive programming, unit tests, PW2 bibliography, and office hours
- Keep conversation actions usable on a narrow screen, show a missing-conversation message, and allow removing a like
- Re-encode `+` in email confirmation links before they reach Orion Users
- Improve keyboard access, contrast, headings, and chat announcements for WCAG 2.2 AA
- Disable the public phone chat and unsigned WhatsApp webhook, sanitize assistant HTML, and add security headers
- Keep the website loading under the new security headers
- Publish the student documentation in Portuguese, with first steps, scheduling rules, privacy, and a docs 404 page
- Render the documentation diagrams under the site security headers
- Finish two-factor sign-in with the challenge from the password step, renew the 15-minute session, and sign out on Orion Users
- Send a password reset link instead of a new password, and ask for the current password before changing two-factor settings
- Load the saved two-factor status, send the current password or an authenticator code when saving those settings, and revalidate the website HTML after a deploy
- Sign in to the VS Code extension in the browser with PKCE

## 0.1.1

### Server

- Send registration confirmation and password recovery from the institutional Google Workspace account
- Build Orion Users from the 0.0.8 commit `446a639`
- Accept a website or VS Code JWT only when Orion Users marks the account email as confirmed

### Web

- Ask the student to confirm the email after registration, before opening conversations
- Show a Portuguese or English message when login is refused because the email is still pending
- Resend the confirmation email from the website
- Keep Google sign-in off unless `VITE_GOOGLE_CLIENT_ID` is set

### Docs

- Describe the institutional sender in the AWS deploy guide and in `.env.example`
- Describe website sign-in with email and password, and with two-factor authentication
- Describe email confirmation and confirmation-email resend before the first sign-in
- Record that Google sign-in stays unused this semester

## 0.1.0

### Server

- Route each message to the programming tutor or the administrative assistant
- Cover Construção de Páginas Web II, Programação para Web II, and Validação e Verificação de Sistemas
- Guide exercise work with a study plan, without handing over a finished solution
- Answer questions about the program, the academic calendar, and the professor from official documents and public pages
- Search discipline pages and program documents in two separate corpora
- Book, look up, move, or cancel a Google Meet with the professor from the same chat
- Detect prompt injection before Bella answers or calls tools
- Keep conversation memory and persist chats, likes, and copies
- Share the same conversations with the website and the VS Code extension
- Verify Orion Users JWTs and keep each student's conversations private
- Run as a Quarkus application on Java 25, with PostgreSQL, pgvector, Redis, and Flyway

### Web

- Sign in with email and password, or with two-factor authentication
- Register, confirm email, recover a password, and manage two-factor settings
- Start, open, rename, search, and hide conversations
- Stream Markdown replies, including tables, links, and LaTeX
- Like and copy an assistant reply
- Follow the browser language in Portuguese or English
- Switch between light and dark themes

### WhatsApp

- Receive text messages and voice notes through the WhatsApp Cloud API webhook
- Transcribe voice notes and reply with the same tutors used on the website
- Show a typing indicator while Bella prepares the answer
- Validate webhook signatures when the Meta app secret is configured
- Keep the channel in the codebase while it is not in use for students

### Docs

- Publish the documentation site at [bella.orion-services.dev/docs](https://bella.orion-services.dev/docs)
- Present the programming tutor, administrative assistant, web chat, VS Code, WhatsApp, authentication, and scheduling
- Note that WhatsApp is in the codebase and is not in use for students at the moment
- Document sign-in, office hours, and the VS Code extension, including Marketplace and Open VSX install
- Keep the README as the project entry point, with local run, packaging, and corpus instructions
- Describe the AWS deploy for the student server and the temporary `main` instance
