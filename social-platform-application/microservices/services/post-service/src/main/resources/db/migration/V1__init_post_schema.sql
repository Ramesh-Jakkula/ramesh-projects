CREATE TABLE posts (
    id            BINARY(16) NOT NULL,
    author_id     BINARY(16) NOT NULL,
    content       TEXT         NOT NULL,
    visibility    VARCHAR(20)  NOT NULL DEFAULT 'PUBLIC',
    like_count    BIGINT NOT NULL DEFAULT 0,
    comment_count BIGINT NOT NULL DEFAULT 0,
    created_at    TIMESTAMP(6) NOT NULL,
    updated_at    TIMESTAMP(6) NOT NULL,
    PRIMARY KEY (id),
    KEY idx_posts_author_created (author_id, created_at DESC),
    KEY idx_posts_created (created_at DESC)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

CREATE TABLE comments (
    id         BINARY(16) NOT NULL,
    post_id    BINARY(16) NOT NULL,
    author_id  BINARY(16) NOT NULL,
    content    VARCHAR(1000) NOT NULL,
    created_at TIMESTAMP(6) NOT NULL,
    updated_at TIMESTAMP(6) NOT NULL,
    PRIMARY KEY (id),
    KEY idx_comments_post_created (post_id, created_at)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

CREATE TABLE likes (
    id         BINARY(16) NOT NULL,
    post_id    BINARY(16) NOT NULL,
    user_id    BINARY(16) NOT NULL,
    created_at TIMESTAMP(6) NOT NULL,
    updated_at TIMESTAMP(6) NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_likes_post_user (post_id, user_id),
    KEY idx_likes_user (user_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;
