CREATE TABLE webhook_delivery_attempts (
    id             UUID PRIMARY KEY,
    delivery_id    UUID NOT NULL REFERENCES webhook_deliveries(id) ON DELETE CASCADE,
    attempt_number INT          NOT NULL,
    attempted_at   TIMESTAMPTZ  NOT NULL,
    http_status    INT,
    response_body  VARCHAR(500),
    error_message  VARCHAR(500),
    duration_ms    INT          NOT NULL
);

CREATE INDEX idx_delivery_attempts_delivery ON webhook_delivery_attempts (delivery_id);
