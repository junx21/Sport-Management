-- W3 (Section 5.3.5): failed notification deliveries, used to measure the delivery rate of G5.
-- Only the channel, the user id and the error: never the e-mail address or the content.
CREATE TABLE delivery_failure (
    id        BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    channel   VARCHAR(20)  NOT NULL,
    user_id   BIGINT REFERENCES app_user (id) ON DELETE SET NULL,
    template  VARCHAR(30)  NOT NULL,
    error     VARCHAR(500) NOT NULL,
    failed_at TIMESTAMPTZ  NOT NULL DEFAULT now()
);
CREATE INDEX ix_delivery_failure_time ON delivery_failure (channel, failed_at);
