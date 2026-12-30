CREATE TABLE IF NOT EXISTS trade_crafts (
    id           CHAR(36)     NOT NULL PRIMARY KEY,
    player       CHAR(36)     NOT NULL,
    recipe       VARCHAR(100) NOT NULL,
    materials    VARCHAR(500) NOT NULL,
    started_at   DATETIME(3)  NOT NULL,
    ready_at     DATETIME(3)  NOT NULL,
    is_protected BOOLEAN      NOT NULL DEFAULT FALSE,
    INDEX by_player (player)
);

CREATE TABLE IF NOT EXISTS trade_recipes (
    player   CHAR(36)     NOT NULL,
    recipe   VARCHAR(100) NOT NULL,
    made     INT          NOT NULL DEFAULT 0,
    is_known BOOLEAN      NOT NULL DEFAULT FALSE,
    PRIMARY KEY (player, recipe)
);
