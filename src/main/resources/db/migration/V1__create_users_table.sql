CREATE TABLE users (
                       id BIGINT PRIMARY KEY,
                       username VARCHAR(30) NOT NULL UNIQUE,
                       firstname VARCHAR(255),
                       lastname VARCHAR(255),
                       avatar VARCHAR(255),
                       email VARCHAR(255) UNIQUE,
                       password VARCHAR(255),
                       totp_secret VARCHAR(255),
                       role INTEGER NOT NULL,
                       type INTEGER NOT NULL,
                       totp_enabled BOOLEAN NOT NULL,
                       totp_forced BOOLEAN NOT NULL,
                       created_timestamp BIGINT NOT NULL,
                       updated_timestamp BIGINT NOT NULL
);