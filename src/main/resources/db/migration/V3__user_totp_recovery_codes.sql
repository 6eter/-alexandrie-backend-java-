CREATE TABLE user_totp_recovery_codes (
                                          id BIGINT PRIMARY KEY,
                                          user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
                                          code VARCHAR(255) NOT NULL,
                                          used BOOLEAN NOT NULL DEFAULT FALSE,
                                          created_timestamp BIGINT NOT NULL
);

CREATE INDEX idx_user_totp_recovery_codes_user_id ON user_totp_recovery_codes (user_id);
CREATE INDEX idx_user_totp_recovery_codes_user_id_used ON user_totp_recovery_codes (user_id, used);