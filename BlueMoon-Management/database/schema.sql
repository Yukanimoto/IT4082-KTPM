-- khoi tao database
CREATE DATABASE IF NOT EXISTS bluemoon_db
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

USE bluemoon_db;

-- bang tai khoan ban quan tri
CREATE TABLE IF NOT EXISTS users (
    id            BIGINT AUTO_INCREMENT PRIMARY KEY,
    full_name     VARCHAR(100) NOT NULL,
    username      VARCHAR(50)  NOT NULL,
    email         VARCHAR(100) NOT NULL,
    phone         VARCHAR(15)  NULL,
    password_hash VARCHAR(255) NOT NULL,
    role          VARCHAR(20)  NOT NULL DEFAULT 'ADMIN',
    is_active     BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at    TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at    TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,

    CONSTRAINT uq_users_username UNIQUE (username),
    CONSTRAINT uq_users_email    UNIQUE (email)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- danh sach token da dang xuat
CREATE TABLE IF NOT EXISTS invalidated_tokens (
    token_id   VARCHAR(100) PRIMARY KEY,
    user_id    BIGINT       NOT NULL,
    expires_at DATETIME     NOT NULL,
    revoked_at TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_invalidated_tokens_user
        FOREIGN KEY (user_id) REFERENCES users(id)
        ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- index ho tro don token het han
CREATE INDEX idx_invalidated_tokens_expires_at ON invalidated_tokens(expires_at);