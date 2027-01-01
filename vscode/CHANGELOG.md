# Change Log

## Unreleased

- Require HTTPS for the Bella and Orion Users URLs, except localhost
- Ignore a server URL that comes from the workspace and keep the user setting
- Skip secret files and `.gitignore` matches when attaching the project, and show the file list before sending
- Use a random nonce in the chat Content Security Policy
- Sign in through the browser with Orion Users PKCE, and renew the session with the refresh token

## 0.1.1

- Ask the student to confirm the account email on the Bella website when Orion Users refuses sign-in
- Show the chat screenshot on the Visual Studio Marketplace and Open VSX pages
- Describe the extension in English on the store listing, with Portuguese and Spanish in the editor
- Point the store links to the Bella website, the extension source on `Scaffolding`, and the GitHub issues

## 0.1.0

- Chat with Bella in the VS Code secondary sidebar
- Sign in with Orion Users email, password, and optional two-factor authentication
- List, open, and start conversations shared with the Bella website
- Stream Markdown replies, including tables, links, and LaTeX
- Like and copy an assistant reply
- Attach the open project with `\project`, the **Attach project** link, or **Bella: Attach project**. The link adds a chip inside the message box, like **Add to Bella**
- Attach a selected code excerpt or terminal excerpt to the next question
- Keep the project and a selection mutually exclusive on the same turn
- Show **Add to Bella** in the editor title bar, the terminal title bar, and the status bar when text is selected, on macOS, Windows, and Linux
- Use the Bella icon on the activity bar, the title bar buttons, and the status bar
- Copy a selection and paste it into Bella's message box to create the same chip when the clipboard matches the current selection
- Store the chip label together with the typed prompt in the conversation history
- Attach a terminal selection from the chat link, the terminal context menu, or the shortcut
- Follow the editor language in Portuguese, English, or Spanish
- Configure the Bella API and Orion Users URLs
- Default to the course server at `https://bella.orion-services.dev`
