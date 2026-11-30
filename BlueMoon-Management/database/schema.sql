CREATE DATABASE IF NOT EXISTS bluemoon_demo CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE bluemoon_demo;
CREATE TABLE IF NOT EXISTS users (
 id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
 username VARCHAR(50) NOT NULL UNIQUE,
 password_hash VARCHAR(100) NOT NULL,
 full_name VARCHAR(100) NOT NULL,
 email VARCHAR(150) NOT NULL,
 phone VARCHAR(20),
 role VARCHAR(20) NOT NULL
);
CREATE TABLE IF NOT EXISTS households (
 id BIGINT NOT NULL PRIMARY KEY,
 code VARCHAR(30) NOT NULL UNIQUE
);
CREATE TABLE IF NOT EXISTS residents (
 id BIGINT NOT NULL PRIMARY KEY,
 full_name VARCHAR(100) NOT NULL
);
CREATE TABLE IF NOT EXISTS household_members (
 id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
 household_id BIGINT NOT NULL,
 resident_id BIGINT NOT NULL UNIQUE,
 relation_to_head VARCHAR(20) NOT NULL,
 head_household_id BIGINT GENERATED ALWAYS AS (CASE WHEN relation_to_head = 'CHU_HO' THEN household_id ELSE NULL END) STORED,
 UNIQUE KEY uq_household_head (head_household_id),
 CONSTRAINT fk_member_household FOREIGN KEY (household_id) REFERENCES households(id),
 CONSTRAINT fk_member_resident FOREIGN KEY (resident_id) REFERENCES residents(id)
);
