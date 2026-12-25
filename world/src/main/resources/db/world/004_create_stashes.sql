CREATE TABLE IF NOT EXISTS world_stashes (
    world     VARCHAR(64) NOT NULL,
    x         INT         NOT NULL,
    y         INT         NOT NULL,
    z         INT         NOT NULL,
    buried_at DATETIME    NOT NULL,
    PRIMARY KEY (world, x, y, z)
);
