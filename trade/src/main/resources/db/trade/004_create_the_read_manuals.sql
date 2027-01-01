CREATE TABLE IF NOT EXISTS trade_manuals (
    player CHAR(36)    NOT NULL,
    manual VARCHAR(20) NOT NULL,
    PRIMARY KEY (player, manual)
);
