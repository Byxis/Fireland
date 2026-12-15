CREATE TABLE IF NOT EXISTS progression_players (
    player       CHAR(36)    NOT NULL PRIMARY KEY,
    level        SMALLINT    NOT NULL,
    experience   INT         NOT NULL,
    nation       VARCHAR(16) NOT NULL,
    kills        INT         NOT NULL,
    choice_right VARCHAR(16) NOT NULL,
    quest_date   DATE        NULL,
    bonus_taken  BOOLEAN     NOT NULL,
    victims_date DATE        NOT NULL
);

CREATE TABLE IF NOT EXISTS progression_level_rewards (
    player CHAR(36) NOT NULL,
    level  SMALLINT NOT NULL,
    PRIMARY KEY (player, level)
);

CREATE TABLE IF NOT EXISTS progression_quests (
    player   CHAR(36)     NOT NULL,
    position TINYINT      NOT NULL,
    quest    VARCHAR(100) NOT NULL,
    amount   INT          NOT NULL,
    finished BOOLEAN      NOT NULL,
    PRIMARY KEY (player, position)
);

CREATE TABLE IF NOT EXISTS progression_quest_blocks (
    player CHAR(36)     NOT NULL,
    quest  VARCHAR(100) NOT NULL,
    world  VARCHAR(100) NOT NULL,
    x      INT          NOT NULL,
    y      INT          NOT NULL,
    z      INT          NOT NULL,
    PRIMARY KEY (player, quest, world, x, y, z)
);

CREATE TABLE IF NOT EXISTS progression_victims (
    player CHAR(36) NOT NULL,
    victim CHAR(36) NOT NULL,
    PRIMARY KEY (player, victim)
);
