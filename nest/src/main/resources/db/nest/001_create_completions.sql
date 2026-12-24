CREATE TABLE IF NOT EXISTS nest_completions (
    player       CHAR(36)    NOT NULL,
    nest         VARCHAR(64) NOT NULL,
    last_success DATETIME(6) NOT NULL,
    last_reward  DATETIME(6) NULL,
    successes    INT         NOT NULL,
    PRIMARY KEY (player, nest)
);
