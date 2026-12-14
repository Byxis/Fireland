CREATE TABLE IF NOT EXISTS economy_tokens (
    player  CHAR(36) NOT NULL PRIMARY KEY,
    balance INT      NOT NULL
);

CREATE TABLE IF NOT EXISTS economy_invoices (
    number        BIGINT AUTO_INCREMENT PRIMARY KEY,
    player        CHAR(36)      NOT NULL,
    amount        INT           NOT NULL,
    balance_after INT           NULL,
    reason        VARCHAR(50)   NOT NULL,
    detail        VARCHAR(1024) NOT NULL,
    author        CHAR(36)      NULL,
    operation     VARCHAR(191)  NULL,
    created_at    DATETIME      NOT NULL,
    UNIQUE INDEX by_operation (operation),
    INDEX by_player (player, created_at)
);

CREATE TABLE IF NOT EXISTS economy_bank_accounts (
    player CHAR(36) NOT NULL PRIMARY KEY,
    money  INT      NOT NULL,
    level  TINYINT  NOT NULL
);

CREATE TABLE IF NOT EXISTS economy_bank_items (
    player CHAR(36)   NOT NULL,
    slot   SMALLINT   NOT NULL,
    item   MEDIUMBLOB NOT NULL,
    PRIMARY KEY (player, slot)
);

CREATE TABLE IF NOT EXISTS economy_boosters (
    id         BIGINT AUTO_INCREMENT PRIMARY KEY,
    buyer      CHAR(36)    NOT NULL,
    level      TINYINT     NOT NULL,
    hours      INT         NOT NULL,
    invoice    BIGINT      NULL,
    price      INT         NOT NULL,
    follows    BIGINT      NULL,
    state      VARCHAR(20) NOT NULL,
    bought_at  DATETIME    NOT NULL,
    started_at DATETIME    NULL,
    ends_at    DATETIME    NULL,
    INDEX by_state (state)
);
