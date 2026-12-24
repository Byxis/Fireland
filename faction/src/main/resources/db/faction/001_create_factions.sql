CREATE TABLE IF NOT EXISTS faction_factions (
    id            INT         NOT NULL PRIMARY KEY,
    name          VARCHAR(16) NOT NULL,
    color         VARCHAR(16) NOT NULL,
    level         SMALLINT    NOT NULL,
    money         INT         NOT NULL,
    friendly_fire BOOLEAN     NOT NULL,
    created_at    DATETIME    NOT NULL
);

CREATE TABLE IF NOT EXISTS faction_members (
    player  CHAR(36)    NOT NULL PRIMARY KEY,
    faction INT         NOT NULL,
    role    VARCHAR(16) NOT NULL,
    since   DATETIME    NOT NULL,
    INDEX (faction)
);

CREATE TABLE IF NOT EXISTS faction_unlocks (
    faction INT         NOT NULL,
    perk    VARCHAR(32) NOT NULL,
    PRIMARY KEY (faction, perk)
);

CREATE TABLE IF NOT EXISTS faction_departures (
    player      CHAR(36)    NOT NULL,
    faction     INT         NOT NULL,
    name        VARCHAR(16) NOT NULL,
    departed_at DATETIME    NOT NULL,
    unread      BOOLEAN     NOT NULL,
    PRIMARY KEY (player, faction)
);
