CREATE TABLE IF NOT EXISTS hub_away_items (
    player      CHAR(36)   NOT NULL,
    slot        TINYINT    NOT NULL,
    item_before MEDIUMBLOB NULL,
    item_after  MEDIUMBLOB NULL,
    PRIMARY KEY (player, slot)
);
