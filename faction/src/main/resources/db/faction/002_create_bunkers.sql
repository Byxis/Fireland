CREATE TABLE IF NOT EXISTS faction_bunkers (
    faction         INT         NOT NULL PRIMARY KEY,
    place           INT         NOT NULL UNIQUE,
    level           SMALLINT    NOT NULL,
    skin            VARCHAR(32) NOT NULL,
    skin_changed_at DATETIME    NULL
);

CREATE TABLE IF NOT EXISTS faction_bunker_stocks (
    faction INT         NOT NULL,
    item    VARCHAR(64) NOT NULL,
    units   BIGINT      NOT NULL,
    since   DATETIME    NOT NULL,
    PRIMARY KEY (faction, item)
);

CREATE TABLE IF NOT EXISTS faction_bunker_items (
    faction INT        NOT NULL,
    chest   SMALLINT   NOT NULL,
    slot    SMALLINT   NOT NULL,
    item    MEDIUMBLOB NOT NULL,
    PRIMARY KEY (faction, chest, slot)
);

CREATE TABLE IF NOT EXISTS faction_visits (
    player CHAR(36)     NOT NULL PRIMARY KEY,
    world  VARCHAR(128) NOT NULL,
    x      DOUBLE       NOT NULL,
    y      DOUBLE       NOT NULL,
    z      DOUBLE       NOT NULL,
    yaw    FLOAT        NOT NULL,
    pitch  FLOAT        NOT NULL
);
