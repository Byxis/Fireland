CREATE TABLE IF NOT EXISTS faction_zone_owners (
    zone        VARCHAR(32) NOT NULL PRIMARY KEY,
    faction     INT         NOT NULL,
    captured_at DATETIME    NOT NULL,
    paid_on     DATE        NOT NULL
);

CREATE TABLE IF NOT EXISTS faction_zone_participants (
    zone   VARCHAR(32) NOT NULL,
    player CHAR(36)    NOT NULL,
    PRIMARY KEY (zone, player)
);

CREATE TABLE IF NOT EXISTS faction_zone_times (
    zone    VARCHAR(32) NOT NULL,
    faction INT         NOT NULL,
    seconds BIGINT      NOT NULL,
    PRIMARY KEY (zone, faction)
);

CREATE TABLE IF NOT EXISTS faction_zone_travels (
    player     CHAR(36) NOT NULL PRIMARY KEY,
    arrived_at DATETIME NOT NULL
);
