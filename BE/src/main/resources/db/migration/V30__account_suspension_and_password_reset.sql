ALTER TABLE users
    ADD COLUMN suspension_reason VARCHAR(450) NULL AFTER is_active,
    ADD COLUMN must_change_password BOOLEAN NOT NULL DEFAULT FALSE AFTER suspension_reason;
