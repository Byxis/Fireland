CREATE TABLE IF NOT EXISTS economy_pocket_money (
    player  CHAR(36)       NOT NULL PRIMARY KEY,
    balance DECIMAL(20, 2) NOT NULL
);
