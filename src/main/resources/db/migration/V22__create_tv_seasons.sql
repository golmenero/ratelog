CREATE TABLE tv_seasons (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    tv_show_id BIGINT NOT NULL,
    season_number INTEGER NOT NULL,
    episode_count INTEGER NOT NULL,
    UNIQUE (tv_show_id, season_number),
    FOREIGN KEY (tv_show_id) REFERENCES tv(id)
);

CREATE INDEX idx_tv_seasons_tv_show_id ON tv_seasons(tv_show_id);
