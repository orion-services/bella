-- Records which channel produced a student message (WEB, VSCODE or WHATSAPP).
-- Hibernate also maps this column; IF EXISTS keeps a fresh database working
-- when Flyway runs before the message table is created.
ALTER TABLE IF EXISTS message
    ADD COLUMN IF NOT EXISTS source VARCHAR(16);
