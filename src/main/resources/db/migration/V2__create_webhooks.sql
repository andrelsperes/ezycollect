CREATE TABLE webhooks (
    id          UUID PRIMARY KEY,
    url         VARCHAR(2048) NOT NULL,
    events      TEXT[]        NOT NULL,
    created_at  TIMESTAMPTZ   NOT NULL,
    updated_at  TIMESTAMPTZ   NOT NULL,
    deleted_at  TIMESTAMPTZ
);

CREATE INDEX idx_webhooks_events ON webhooks USING GIN (events);
