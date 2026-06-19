ALTER TABLE refresh_tokens
    ADD COLUMN IF NOT EXISTS scope VARCHAR(512);

UPDATE refresh_tokens
SET scope = 'openid profile'
WHERE scope IS NULL;
