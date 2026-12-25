CREATE TABLE IF NOT EXISTS notebook_kills (
    player   CHAR(36)     NOT NULL,
    creature VARCHAR(100) NOT NULL,
    number   INT          NOT NULL,
    PRIMARY KEY (player, creature)
);

CREATE TABLE IF NOT EXISTS notebook_discoveries (
    player CHAR(36)     NOT NULL,
    kind   VARCHAR(16)  NOT NULL,
    name   VARCHAR(100) NOT NULL,
    PRIMARY KEY (player, kind, name)
);
