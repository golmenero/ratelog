CREATE TABLE episode_progress (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id BIGINT NOT NULL,
    tv_show_id BIGINT NOT NULL,
    season_number INTEGER NOT NULL,
    episode_number INTEGER NOT NULL,
    updated_at_epoch_ms BIGINT NOT NULL,
    UNIQUE (user_id, tv_show_id, season_number),
    FOREIGN KEY (user_id) REFERENCES users(id),
    FOREIGN KEY (tv_show_id) REFERENCES tv(id)
);
