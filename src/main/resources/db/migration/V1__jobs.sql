-- The whole schema of uxmJobs.
--
-- Every table a player's progress lives in, and every table a protection lives in. The second group is the
-- reason the network case has to be stated honestly: the income cap counters, the decay counters and the
-- block ledger are shared state and not only player rows, so a network that splits them splits the
-- protections too.
--
-- Three of these grow without bound and each carries a retention policy in config.conf: the block ledger,
-- the explored chunks and the payout log.

-- One row per job a player holds. The experience is the state and the level is read from it: two numbers
-- that mean the same thing drift, and the one that drifts is the one a player notices.
CREATE TABLE IF NOT EXISTS {prefix}employment (
    player_id  VARCHAR(36) NOT NULL,
    job        VARCHAR(32) NOT NULL,
    experience DOUBLE PRECISION NOT NULL,
    joined_at  BIGINT      NOT NULL,
    PRIMARY KEY (player_id, job)
);

-- One row per job a player left. Nothing here is ever deleted on a timer. You keep what you did and you
-- lose what you are paid, and departures is what grades the loss on the return.
CREATE TABLE IF NOT EXISTS {prefix}archive (
    player_id  VARCHAR(36) NOT NULL,
    job        VARCHAR(32) NOT NULL,
    experience DOUBLE PRECISION NOT NULL,
    left_at    BIGINT      NOT NULL,
    departures INT         NOT NULL,
    PRIMARY KEY (player_id, job)
);

-- The points balance. Points are earned from the work and spent only in the job shop.
CREATE TABLE IF NOT EXISTS {prefix}points (
    player_id VARCHAR(36) NOT NULL,
    balance   DOUBLE PRECISION NOT NULL,
    PRIMARY KEY (player_id)
);

-- The exact ledger of blocks a player placed.
--
-- The flag is persistent and not a timer. What is capped is how long a row is kept before the prune drops
-- it, which is a storage decision and not a game one.
CREATE TABLE IF NOT EXISTS {prefix}ledger (
    world     VARCHAR(64) NOT NULL,
    x         INT         NOT NULL,
    y         INT         NOT NULL,
    z         INT         NOT NULL,
    marked_at BIGINT      NOT NULL,
    paid      INT         NOT NULL,
    PRIMARY KEY (world, x, y, z)
);

CREATE INDEX {prefix}ledger_marked_at ON {prefix}ledger (marked_at);

-- How many times one player has worked one target in one region. The count comes back down on its own, so
-- a row that has recovered to nothing is dropped by the prune.
CREATE TABLE IF NOT EXISTS {prefix}decay (
    player_id  VARCHAR(36) NOT NULL,
    target     VARCHAR(64) NOT NULL,
    world      VARCHAR(64) NOT NULL,
    region_x   INT         NOT NULL,
    region_z   INT         NOT NULL,
    count      INT         NOT NULL,
    updated_at BIGINT      NOT NULL,
    PRIMARY KEY (player_id, target, world, region_x, region_z)
);

CREATE INDEX {prefix}decay_updated_at ON {prefix}decay (updated_at);

-- The gross earned per player per currency in the current window. The gross, not what survived the curve:
-- the cap is a function of how much work was done and not of how much of it was paid.
CREATE TABLE IF NOT EXISTS {prefix}income (
    player_id    VARCHAR(36) NOT NULL,
    currency     VARCHAR(16) NOT NULL,
    gross        DOUBLE PRECISION NOT NULL,
    window_start BIGINT      NOT NULL,
    PRIMARY KEY (player_id, currency)
);

-- A timed booster. It is a row and not a task, which is what makes it survive a restart: an operator who
-- starts a two hour boost and restarts an hour in has an hour of boost left.
CREATE TABLE IF NOT EXISTS {prefix}booster (
    id         VARCHAR(64) NOT NULL,
    player_id  VARCHAR(36),
    multiplier VARCHAR(255) NOT NULL,
    jobs       VARCHAR(255) NOT NULL,
    currencies VARCHAR(64)  NOT NULL,
    expires_at BIGINT       NOT NULL,
    PRIMARY KEY (id)
);

-- A contract a player signed, and the promotion goal running under it.
CREATE TABLE IF NOT EXISTS {prefix}contract (
    player_id         VARCHAR(36) NOT NULL,
    contract_id       VARCHAR(64) NOT NULL,
    job               VARCHAR(32) NOT NULL,
    signed_at         BIGINT      NOT NULL,
    expires_at        BIGINT      NOT NULL,
    points            DOUBLE PRECISION NOT NULL,
    promotion_goal    DOUBLE PRECISION NOT NULL,
    promotion_due     BIGINT      NOT NULL,
    promotion_settled INT         NOT NULL,
    PRIMARY KEY (player_id, contract_id)
);

CREATE INDEX {prefix}contract_expires_at ON {prefix}contract (expires_at);

-- A block a work zone owes back to the world. The regeneration task reads these in batches, because a pass
-- that restored a whole mine at once would stall the region thread it runs on.
CREATE TABLE IF NOT EXISTS {prefix}zone_block (
    zone      VARCHAR(64) NOT NULL,
    world     VARCHAR(64) NOT NULL,
    x         INT         NOT NULL,
    y         INT         NOT NULL,
    z         INT         NOT NULL,
    material  VARCHAR(64) NOT NULL,
    restore_at BIGINT     NOT NULL,
    PRIMARY KEY (world, x, y, z)
);

CREATE INDEX {prefix}zone_block_restore_at ON {prefix}zone_block (restore_at);

-- A chunk a player has visited. This writes a row per chunk per player, which is why the explore action
-- ships switched off and why this table carries a hard cap as well as a retention window.
CREATE TABLE IF NOT EXISTS {prefix}explored (
    player_id  VARCHAR(36) NOT NULL,
    world      VARCHAR(64) NOT NULL,
    chunk_x    INT         NOT NULL,
    chunk_z    INT         NOT NULL,
    visited_at BIGINT      NOT NULL,
    PRIMARY KEY (player_id, world, chunk_x, chunk_z)
);

CREATE INDEX {prefix}explored_visited_at ON {prefix}explored (visited_at);

-- Every payment this plugin made. A plugin whose whole purpose is to create money should be able to say
-- how much it created and from what, and nobody in this market can.
CREATE TABLE IF NOT EXISTS {prefix}payout (
    player_id  VARCHAR(36) NOT NULL,
    job        VARCHAR(32) NOT NULL,
    action_key VARCHAR(96) NOT NULL,
    currency   VARCHAR(16) NOT NULL,
    amount     DOUBLE PRECISION NOT NULL,
    paid_at    BIGINT      NOT NULL
);

CREATE INDEX {prefix}payout_paid_at ON {prefix}payout (paid_at);
CREATE INDEX {prefix}payout_player ON {prefix}payout (player_id, paid_at);

-- A join sign or a top list sign, whose layout the operator writes.
--
-- The place a top sign shows is called place and not rank, because RANK is a reserved word in MySQL 8 and a
-- column called that has to be quoted in every statement that names it. One word here is cheaper than a
-- quoting rule nobody remembers.
CREATE TABLE IF NOT EXISTS {prefix}sign (
    world VARCHAR(64) NOT NULL,
    x     INT         NOT NULL,
    y     INT         NOT NULL,
    z     INT         NOT NULL,
    kind  VARCHAR(16) NOT NULL,
    job   VARCHAR(32) NOT NULL,
    place INT         NOT NULL,
    PRIMARY KEY (world, x, y, z)
);
