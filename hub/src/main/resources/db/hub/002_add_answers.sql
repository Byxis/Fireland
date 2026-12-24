ALTER TABLE hub_players
    ADD COLUMN IF NOT EXISTS rules_version     INT      NULL,
    ADD COLUMN IF NOT EXISTS rules_accepted_at DATETIME NULL,
    ADD COLUMN IF NOT EXISTS old_enough        BOOLEAN  NULL,
    ADD COLUMN IF NOT EXISTS age_answered_at   DATETIME NULL;
