CREATE TABLE IF NOT EXISTS world_envoy (
    world   VARCHAR(64) NOT NULL,
    x       INT         NOT NULL,
    y       INT         NOT NULL,
    z       INT         NOT NULL,
    kind    VARCHAR(16) NOT NULL,
    look    VARCHAR(16) NOT NULL,
    ends_at DATETIME    NOT NULL,
    claimed BOOLEAN     NOT NULL,
    content MEDIUMBLOB  NOT NULL,
    PRIMARY KEY (world, x, y, z)
);
