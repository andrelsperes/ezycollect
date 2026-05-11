CREATE TABLE payments (
    id              UUID PRIMARY KEY,
    first_name      VARCHAR(100) NOT NULL,
    last_name       VARCHAR(100) NOT NULL,
    zip_code        VARCHAR(20)  NOT NULL,
    card_last4      VARCHAR(4)   NOT NULL,
    card_brand      VARCHAR(20),
    gateway_token   VARCHAR(255) NOT NULL,
    status          VARCHAR(20)  NOT NULL,
    gateway_error   VARCHAR(500),
    created_at      TIMESTAMPTZ  NOT NULL
);
