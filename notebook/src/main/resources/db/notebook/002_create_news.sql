CREATE TABLE IF NOT EXISTS notebook_news (
    player CHAR(36)     NOT NULL,
    page   VARCHAR(100) NOT NULL,
    PRIMARY KEY (player, page)
);
