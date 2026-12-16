-- Existing and new rooms start with quiet membership changes.
ALTER TABLE rooms ADD COLUMN show_join_notices INTEGER NOT NULL DEFAULT 0 CHECK (show_join_notices IN (0,1));
ALTER TABLE rooms ADD COLUMN show_leave_notices INTEGER NOT NULL DEFAULT 0 CHECK (show_leave_notices IN (0,1));
