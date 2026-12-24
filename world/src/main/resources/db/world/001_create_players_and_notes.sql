CREATE TABLE IF NOT EXISTS world_players (
    player         CHAR(36) NOT NULL PRIMARY KEY,
    ambient_sounds BOOLEAN  NOT NULL DEFAULT TRUE
);

CREATE TABLE IF NOT EXISTS world_notes (
    world   VARCHAR(64) NOT NULL,
    x       INT         NOT NULL,
    y       INT         NOT NULL,
    z       INT         NOT NULL,
    french  TEXT        NOT NULL,
    english TEXT        NOT NULL,
    PRIMARY KEY (world, x, y, z)
);
