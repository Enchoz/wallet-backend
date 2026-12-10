CREATE TABLE wallets (
    id            UUID         PRIMARY KEY,
    username      VARCHAR(30)  NOT NULL,
    full_name     VARCHAR(100) NOT NULL,
    balance_kobo  BIGINT       NOT NULL,
    currency      VARCHAR(3)   NOT NULL,
    created_at    TIMESTAMPTZ  NOT NULL,
    CONSTRAINT wallets_username_key UNIQUE (username),
    CONSTRAINT wallets_balance_non_negative CHECK (balance_kobo >= 0),
    CONSTRAINT wallets_currency_ngn CHECK (currency = 'NGN')
);

CREATE TABLE wallet_transactions (
    id                     UUID         PRIMARY KEY,
    wallet_id              UUID         NOT NULL REFERENCES wallets (id),
    type                   VARCHAR(20)  NOT NULL,
    amount_kobo            BIGINT       NOT NULL,
    balance_after_kobo     BIGINT       NOT NULL,
    description            VARCHAR(255),
    merchant               VARCHAR(100),
    card_last4             VARCHAR(4),
    idempotency_key        VARCHAR(80),
    transfer_group_id      UUID,
    counterparty_wallet_id UUID REFERENCES wallets (id),
    created_at             TIMESTAMPTZ  NOT NULL,
    CONSTRAINT wallet_transactions_amount_positive CHECK (amount_kobo > 0),
    CONSTRAINT wallet_transactions_type CHECK (
        type IN ('FUND', 'DEBIT', 'TRANSFER_IN', 'TRANSFER_OUT')
    )
);

CREATE UNIQUE INDEX wallet_transactions_wallet_idempotency_uq
    ON wallet_transactions (wallet_id, idempotency_key)
    WHERE idempotency_key IS NOT NULL;

CREATE INDEX wallet_transactions_history_idx
    ON wallet_transactions (wallet_id, created_at DESC, id DESC);

CREATE TABLE idempotency_records (
    id               UUID        PRIMARY KEY,
    wallet_id        UUID        NOT NULL REFERENCES wallets (id),
    idempotency_key  VARCHAR(80) NOT NULL,
    operation        VARCHAR(20) NOT NULL,
    request_hash     VARCHAR(64) NOT NULL,
    response_status  INTEGER     NOT NULL,
    response_body    TEXT        NOT NULL,
    created_at       TIMESTAMPTZ NOT NULL,
    CONSTRAINT idempotency_records_wallet_key UNIQUE (wallet_id, idempotency_key),
    CONSTRAINT idempotency_records_operation CHECK (
        operation IN ('FUND', 'DEBIT', 'TRANSFER')
    )
);
