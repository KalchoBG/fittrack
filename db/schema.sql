-- FitTrack: схема на базата данни (MySQL 8.x)
-- Прилага се директно в MySQL Workbench: File -> Open SQL Script -> schema.sql

CREATE DATABASE IF NOT EXISTS fittrack
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE fittrack;

CREATE TABLE IF NOT EXISTS subscriptions (
    id               INT AUTO_INCREMENT PRIMARY KEY,
    member_name      VARCHAR(100) NOT NULL,
    plan_type        ENUM('MONTHLY', 'QUARTERLY', 'YEARLY') NOT NULL,
    price            DECIMAL(10, 2) NOT NULL CHECK (price > 0),
    remaining_visits INT NOT NULL CHECK (remaining_visits >= 0),
    active           BOOLEAN NOT NULL DEFAULT TRUE
) ENGINE = InnoDB;

CREATE TABLE IF NOT EXISTS visits (
    id              INT AUTO_INCREMENT PRIMARY KEY,
    subscription_id INT NOT NULL,
    visited_at      TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_visits_subscription
        FOREIGN KEY (subscription_id) REFERENCES subscriptions (id)
        ON DELETE CASCADE
) ENGINE = InnoDB;

CREATE INDEX idx_visits_subscription ON visits (subscription_id);
CREATE INDEX idx_visits_date ON visits (visited_at);
