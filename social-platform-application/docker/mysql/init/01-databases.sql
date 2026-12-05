-- Separate schemas used by the User, Post and Notification services.
CREATE DATABASE IF NOT EXISTS social_user_db
  CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE DATABASE IF NOT EXISTS social_post_db
  CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE DATABASE IF NOT EXISTS social_notifications_db
  CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
