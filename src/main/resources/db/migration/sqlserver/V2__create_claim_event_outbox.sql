CREATE TABLE claim_event_outbox (
    id uniqueidentifier NOT NULL PRIMARY KEY,
    aggregate_id uniqueidentifier NOT NULL,
    event_type varchar(100) NOT NULL,
    payload varchar(4000) NOT NULL,
    occurred_at datetimeoffset(7) NOT NULL,
    published_at datetimeoffset(7),
    attempt_count int NOT NULL CONSTRAINT df_claim_event_outbox_attempt_count DEFAULT 0,
    last_error varchar(1000)
);

CREATE INDEX idx_claim_event_outbox_pending ON claim_event_outbox (published_at, occurred_at);
