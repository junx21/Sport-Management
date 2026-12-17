-- G5 (>= 99 % e-mail delivery): delivered and failed notifications per day and channel.
-- Stored in the database so the rate survives restarts of the free-tier server.
-- Only counters: no user, address or content.
CREATE TABLE delivery_stats (
    stat_date DATE        NOT NULL,
    channel   VARCHAR(20) NOT NULL,
    delivered INTEGER     NOT NULL DEFAULT 0 CHECK (delivered >= 0),
    failed    INTEGER     NOT NULL DEFAULT 0 CHECK (failed >= 0),
    PRIMARY KEY (stat_date, channel)
);
