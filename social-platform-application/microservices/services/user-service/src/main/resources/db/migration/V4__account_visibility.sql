ALTER TABLE user_settings ADD COLUMN visibility VARCHAR(20) NOT NULL DEFAULT 'PUBLIC' AFTER user_id;
UPDATE user_settings SET visibility = CASE WHEN private_profile = TRUE THEN 'PRIVATE' ELSE 'PUBLIC' END;
ALTER TABLE user_settings DROP COLUMN private_profile;
