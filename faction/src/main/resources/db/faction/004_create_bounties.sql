CREATE TABLE IF NOT EXISTS faction_bounties (
    target    CHAR(36) NOT NULL PRIMARY KEY,
    amount    BIGINT   NOT NULL,
    raised_at DATETIME NOT NULL
);
