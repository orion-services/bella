-- Records whether an agent reply was liked by the student. Hibernate also maps
-- this column; IF EXISTS keeps a fresh database working when Flyway runs before
-- the message table is created.
ALTER TABLE IF EXISTS message
    ADD COLUMN IF NOT EXISTS liked BOOLEAN NOT NULL DEFAULT FALSE;
