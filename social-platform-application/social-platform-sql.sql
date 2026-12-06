-- =====================================================
-- CREATE DATABASES
-- One database per microservice (user, post, notification)
-- =====================================================

-- Database for the user service
CREATE DATABASE IF NOT EXISTS social_user_db
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

-- Database for the post service
CREATE DATABASE IF NOT EXISTS social_post_db
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

-- Database for the notification service
CREATE DATABASE IF NOT EXISTS social_notifications_db
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

-- List all databases on the server to confirm they were created
SHOW DATABASES;


-- =====================================================
-- DROP DATABASES (destructive - uncomment only when needed)
-- Deletes the database and ALL its data permanently
-- =====================================================
-- DROP DATABASE IF EXISTS social_user_db;
-- DROP DATABASE IF EXISTS social_post_db;
-- DROP DATABASE IF EXISTS social_notifications_db;


-- =====================================================
-- social_user_db
-- =====================================================

-- Switch to the user database
USE social_user_db;

-- List all tables in this database
SHOW TABLES;

-- Users: BIN_TO_UUID converts the binary id into a readable UUID
SELECT
    BIN_TO_UUID(id) AS user_id,
    email,
    username,
    status
FROM users;

-- User profiles: one profile per user (user_id links to users.id)
SELECT
    BIN_TO_UUID(id)      AS id,
    BIN_TO_UUID(user_id) AS user_id,
    first_name,
    last_name,
    bio,
    avatar_url,
    date_of_birth,
    created_at,
    updated_at
FROM user_profiles;

-- User settings: visibility (PUBLIC/PRIVATE) and email notification flag
SELECT
    BIN_TO_UUID(id)      AS id,
    BIN_TO_UUID(user_id) AS user_id,
    visibility,
    email_notifications,
    created_at,
    updated_at
FROM user_settings;

-- Refresh tokens: one row per login; token is a plain string, so no conversion
SELECT
    BIN_TO_UUID(id)      AS id,
    BIN_TO_UUID(user_id) AS user_id,
    token,
    expires_at,
    revoked,
    created_at,
    updated_at
FROM refresh_tokens;

-- Outbox events: events waiting to be (or already) published to Kafka
-- published_at is NULL until the event is sent
SELECT
    BIN_TO_UUID(id) AS id,
    topic,
    payload_type,
    event_key,
    payload,
    created_at,
    updated_at,
    published_at
FROM outbox_events;

-- Follows: who follows whom (follower -> followee)
SELECT
    BIN_TO_UUID(id)          AS id,
    BIN_TO_UUID(follower_id) AS follower_id,
    BIN_TO_UUID(followee_id) AS followee_id,
    created_at,
    updated_at
FROM follows;

-- Flyway migration history: which DB migrations have been applied
SELECT * FROM flyway_schema_history;


-- =====================================================
-- social_post_db
-- =====================================================

-- Switch to the post database
USE social_post_db;

-- List all tables in this database
SHOW TABLES;

-- Posts: author_id is the user who wrote the post
SELECT
    BIN_TO_UUID(id)        AS id,
    BIN_TO_UUID(author_id) AS author_id,
    content,
    visibility,
    like_count,
    comment_count,
    created_at,
    updated_at,
    version
FROM posts;

-- Likes: which user liked which post
SELECT
    BIN_TO_UUID(id)      AS id,
    BIN_TO_UUID(post_id) AS post_id,
    BIN_TO_UUID(user_id) AS user_id,
    created_at,
    updated_at
FROM likes;

-- Comments: comments written on posts
SELECT
    BIN_TO_UUID(id)        AS id,
    BIN_TO_UUID(post_id)   AS post_id,
    BIN_TO_UUID(author_id) AS author_id,
    content,
    created_at,
    updated_at
FROM comments;

-- Outbox events for the post service (e.g. PostEvent sent to posts.events)
SELECT
    BIN_TO_UUID(id) AS id,
    topic,
    payload_type,
    event_key,
    payload,
    created_at,
    updated_at,
    published_at
FROM outbox_events;

-- Flyway migration history for this database
SELECT * FROM flyway_schema_history;


-- =====================================================
-- social_notifications_db
-- =====================================================

-- Switch to the notifications database
USE social_notifications_db;

-- List all tables in this database
SHOW TABLES;

-- Notifications: recipient gets notified about an action by actor
-- post_id / comment_id are NULL for follow notifications
SELECT
    BIN_TO_UUID(id)           AS id,
    BIN_TO_UUID(recipient_id) AS recipient_id,
    BIN_TO_UUID(actor_id)     AS actor_id,
    type,
    BIN_TO_UUID(post_id)      AS post_id,
    BIN_TO_UUID(comment_id)   AS comment_id,
    message,
    read_at,
    created_at,
    updated_at
FROM notifications;

-- Flyway migration history for this database
SELECT * FROM flyway_schema_history;