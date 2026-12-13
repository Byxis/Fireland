CREATE TABLE IF NOT EXISTS analytics_facts (
    id             BIGINT AUTO_INCREMENT PRIMARY KEY,
    type           VARCHAR(50)    NOT NULL,
    subject        VARCHAR(100)   NULL,
    amount         DECIMAL(15, 2) NULL,
    player         CHAR(36)       NOT NULL,
    world          VARCHAR(64)    NOT NULL,
    x              INT            NOT NULL,
    y              INT            NOT NULL,
    z              INT            NOT NULL,
    occurred_at    DATETIME       NOT NULL,
    server_version VARCHAR(20)    NOT NULL,
    INDEX by_type (type, occurred_at),
    INDEX by_date (occurred_at)
);
