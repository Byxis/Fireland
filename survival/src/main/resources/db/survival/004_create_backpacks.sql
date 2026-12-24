CREATE TABLE IF NOT EXISTS survival_backpacks (
    number  CHAR(36)   NOT NULL PRIMARY KEY,
    holder  CHAR(36)   NOT NULL,
    content MEDIUMBLOB NOT NULL
);
