CREATE TABLE IF NOT EXISTS economy_unlocks (
    operation  VARCHAR(191) NOT NULL PRIMARY KEY,
    player     CHAR(36)     NOT NULL,
    permission VARCHAR(255) NOT NULL
);
