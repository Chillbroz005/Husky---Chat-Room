ALTER TABLE accounts ADD COLUMN google_sub TEXT;
CREATE UNIQUE INDEX accounts_google_sub ON accounts(google_sub) WHERE google_sub IS NOT NULL;
