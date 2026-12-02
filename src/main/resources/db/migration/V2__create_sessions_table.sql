CREATE TABLE sessions (
id BIGINT PRIMARY KEY,
user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
refresh_token VARCHAR(512) NOT NULL,
expire_token BIGINT NOT NULL,
last_refresh_timestamp BIGINT NOT NULL,
active INTEGER NOT NULL DEFAULT 1,
ip_adress VARCHAR(100),
user_agent TEXT,
location VARCHAR(255),
type VARCHAR(64),
login_timestamp BIGINT NOT NULL,
logout_timestamp BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX idx_sessions_user_id ON sessions (user_id);
CREATE INDEX idx_sessions_refresh_token ON sessions (refresh_token);
CREATE INDEX idx_sessions_user_id_active ON sessions (user_id, active);