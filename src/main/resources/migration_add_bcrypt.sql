-- ============================================================
-- Migration: Add BCrypt Password Hashing Support
-- ============================================================
-- Run this AFTER the main database.sql to upgrade existing installations
-- ============================================================

USE fleet_db;

-- 1. Increase password column length to support BCrypt hashes (60 chars)
ALTER TABLE users MODIFY COLUMN password VARCHAR(255) NOT NULL;

-- 2. Repair demo passwords that were seeded as plain text or invalid hashes.
-- Custom passwords and any other user rows are left unchanged.
UPDATE users
SET password = '$2a$10$82kwQbpUEW7UtIQbZzkDi.Wp8E3nD8MqDnc9M3PDLzFJ9NSI6e8ha'
WHERE email = 'admin@fleet.com'
  AND password IN (
      'admin123',
      '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVEFDa'
  );

UPDATE users
SET password = '$2a$10$w.YSg5wezfYrbrbZ7J6qmehWCDRg5C49GirrBHfDgtXGIl801TRAK'
WHERE email = 'manager@fleet.com'
  AND password IN (
      'manager123',
      '$2a$10$8K1p/a0dURXAm7QiTRqUauV9.WhTD.3jG1w4Z5Z5Z5Z5Z5Z5Z5Z5Z5'
  );

UPDATE users
SET password = '$2a$10$5xJ7GXVGn/5eFD75oBFD/u8dZma57/6LXVI51zXv3drx.EmnCtCLm'
WHERE email = 'driver@fleet.com'
  AND password IN (
      'driver123',
      '$2a$10$X7yJ9mN2pQ3rS4tU5vW6xY7zA8bC9dE0fG1hI2jK3lM4nO5pQ6rS7'
  );

-- 3. Add password_changed flag to track migrations
SET @password_migrated_exists = (
    SELECT COUNT(*)
    FROM information_schema.columns
    WHERE table_schema = DATABASE()
      AND table_name = 'users'
      AND column_name = 'password_migrated'
);
SET @password_migrated_sql = IF(
    @password_migrated_exists = 0,
    'ALTER TABLE users ADD COLUMN password_migrated BOOLEAN NOT NULL DEFAULT FALSE',
    'SELECT ''password_migrated already exists'' AS message'
);
PREPARE password_migrated_stmt FROM @password_migrated_sql;
EXECUTE password_migrated_stmt;
DEALLOCATE PREPARE password_migrated_stmt;

-- 4. Add last_login tracking
SET @last_login_exists = (
    SELECT COUNT(*)
    FROM information_schema.columns
    WHERE table_schema = DATABASE()
      AND table_name = 'users'
      AND column_name = 'last_login'
);
SET @last_login_sql = IF(
    @last_login_exists = 0,
    'ALTER TABLE users ADD COLUMN last_login DATETIME DEFAULT NULL',
    'SELECT ''last_login already exists'' AS message'
);
PREPARE last_login_stmt FROM @last_login_sql;
EXECUTE last_login_stmt;
DEALLOCATE PREPARE last_login_stmt;

-- 5. Add failed_login_attempts for brute force protection
SET @failed_login_attempts_exists = (
    SELECT COUNT(*)
    FROM information_schema.columns
    WHERE table_schema = DATABASE()
      AND table_name = 'users'
      AND column_name = 'failed_login_attempts'
);
SET @failed_login_attempts_sql = IF(
    @failed_login_attempts_exists = 0,
    'ALTER TABLE users ADD COLUMN failed_login_attempts INT NOT NULL DEFAULT 0',
    'SELECT ''failed_login_attempts already exists'' AS message'
);
PREPARE failed_login_attempts_stmt FROM @failed_login_attempts_sql;
EXECUTE failed_login_attempts_stmt;
DEALLOCATE PREPARE failed_login_attempts_stmt;

-- 6. Add account_locked_until for temporary lockout
SET @account_locked_until_exists = (
    SELECT COUNT(*)
    FROM information_schema.columns
    WHERE table_schema = DATABASE()
      AND table_name = 'users'
      AND column_name = 'account_locked_until'
);
SET @account_locked_until_sql = IF(
    @account_locked_until_exists = 0,
    'ALTER TABLE users ADD COLUMN account_locked_until DATETIME DEFAULT NULL',
    'SELECT ''account_locked_until already exists'' AS message'
);
PREPARE account_locked_until_stmt FROM @account_locked_until_sql;
EXECUTE account_locked_until_stmt;
DEALLOCATE PREPARE account_locked_until_stmt;

-- Verify migration
SELECT id, email, name, role_id, password_migrated, last_login FROM users;