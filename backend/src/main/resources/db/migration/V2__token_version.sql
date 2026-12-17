-- Revocation counter for issued tokens.
--
-- A signed JWT cannot be withdrawn, so the only way to make a stolen refresh
-- token useless — or to honour a logout — is for the token to name a version the
-- server can move past. Incrementing this column invalidates every outstanding
-- access and refresh token for the user.
ALTER TABLE users ADD COLUMN token_version INTEGER NOT NULL DEFAULT 0;
