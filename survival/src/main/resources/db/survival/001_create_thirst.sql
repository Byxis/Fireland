CREATE TABLE IF NOT EXISTS survival_players (
    player            CHAR(36)     NOT NULL PRIMARY KEY,
    thirst            DECIMAL(5, 2) NOT NULL,
    next_purification DATETIME     NULL
);
