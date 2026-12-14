-- Keep retry receipts until the room expires, even if its message is removed.
CREATE TABLE IF NOT EXISTS message_send_receipts (
  room_id TEXT NOT NULL REFERENCES rooms(id) ON DELETE CASCADE,
  sender_id TEXT NOT NULL,
  client_send_id TEXT NOT NULL,
  payload_hash TEXT NOT NULL,
  message_id INTEGER NOT NULL,
  PRIMARY KEY (room_id, sender_id, client_send_id)
) WITHOUT ROWID;
