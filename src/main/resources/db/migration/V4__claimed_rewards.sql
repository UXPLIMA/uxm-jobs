-- The level rewards a player has claimed. A reward written with automatic = false waits in the
-- levels window until the player clicks it, and is claimed once: a row here is that click.
CREATE TABLE IF NOT EXISTS {prefix}reward_claim (
    player_id  VARCHAR(36) NOT NULL,
    job        VARCHAR(64) NOT NULL,
    level      INTEGER     NOT NULL,
    claimed_at BIGINT      NOT NULL,
    PRIMARY KEY (player_id, job, level)
);
