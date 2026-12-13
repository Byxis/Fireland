CREATE TABLE IF NOT EXISTS players (
    uuid VARCHAR(36) CHARACTER SET utf8mb3 COLLATE utf8mb3_uca1400_ai_ci NOT NULL PRIMARY KEY,
    name VARCHAR(16) NOT NULL,
    first_joined DATETIME NOT NULL
);

CREATE TABLE IF NOT EXISTS items (
    item_name VARCHAR(64) NOT NULL PRIMARY KEY,
    recipe_name VARCHAR(128) DEFAULT NULL,
    item VARCHAR(32) NOT NULL,
    durability INT(3) NOT NULL,
    custom_model_data INT(20) NOT NULL DEFAULT 0,
    command VARCHAR(512) NOT NULL
);
