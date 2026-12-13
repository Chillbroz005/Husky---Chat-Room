-- Archive records atomically with their removal from the live tables.
-- Archive rows have no live foreign keys so room and account deletes can finish normally.
CREATE TABLE IF NOT EXISTS retained_messages (
  message_id INTEGER PRIMARY KEY,
  room_id TEXT NOT NULL,
  sender_id TEXT NOT NULL,
  display_name TEXT NOT NULL,
  kind TEXT NOT NULL,
  text TEXT NOT NULL,
  gif_url TEXT NOT NULL,
  created_at INTEGER NOT NULL,
  edited_at INTEGER,
  reply_to_id INTEGER,
  archived_at INTEGER NOT NULL,
  retain_until INTEGER NOT NULL,
  hold_reference TEXT
);
CREATE INDEX IF NOT EXISTS retained_messages_room ON retained_messages(room_id, created_at);
CREATE INDEX IF NOT EXISTS retained_messages_due ON retained_messages(retain_until)
  WHERE hold_reference IS NULL;

CREATE TABLE IF NOT EXISTS retained_registrations (
  account_id TEXT PRIMARY KEY,
  username TEXT NOT NULL,
  email TEXT,
  registered_at INTEGER NOT NULL,
  archived_at INTEGER NOT NULL,
  retain_until INTEGER NOT NULL,
  hold_reference TEXT
);
CREATE INDEX IF NOT EXISTS retained_registrations_due ON retained_registrations(retain_until)
  WHERE hold_reference IS NULL;

-- Covers room expiry and deletion via the messages foreign key, and individual removals.
CREATE TRIGGER IF NOT EXISTS retain_deleted_message
BEFORE DELETE ON messages
WHEN OLD.kind IN ('text', 'gif')
BEGIN
  INSERT INTO retained_messages (
    message_id, room_id, sender_id, display_name, kind, text, gif_url,
    created_at, edited_at, reply_to_id, archived_at, retain_until
  ) VALUES (
    OLD.id, OLD.room_id, OLD.sender_id, OLD.display_name, OLD.kind, OLD.text, OLD.gif_url,
    OLD.created_at, OLD.edited_at, OLD.reply_to_id,
    unixepoch('now') * 1000, unixepoch('now', '+1 year') * 1000
  ) ON CONFLICT(message_id) DO NOTHING;
END;

CREATE TRIGGER IF NOT EXISTS retain_deleted_registration
BEFORE DELETE ON accounts
BEGIN
  INSERT INTO retained_registrations (
    account_id, username, email, registered_at, archived_at, retain_until
  ) VALUES (
    OLD.id, OLD.username, OLD.email, OLD.created_at,
    unixepoch('now') * 1000, unixepoch('now', '+1 year') * 1000
  ) ON CONFLICT(account_id) DO NOTHING;
END;
