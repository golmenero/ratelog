CREATE TABLE alerts (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    actor_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    type VARCHAR(20) NOT NULL,
    media_type VARCHAR(10) NOT NULL,
    media_id BIGINT NOT NULL,
    season_number INT,
    list_id BIGINT REFERENCES custom_lists(id) ON DELETE CASCADE,
    created_at_epoch_ms BIGINT NOT NULL
);

CREATE INDEX idx_alerts_user_created ON alerts(user_id, created_at_epoch_ms DESC);
CREATE INDEX idx_users_follows_followed ON users_follows(followed_id);
