-- Money is stored as an integer number of minor units (cents, kopecks): no rounding errors.
CREATE TABLE accounts (
    id         UUID         PRIMARY KEY,
    type       VARCHAR(16)  NOT NULL,
    owner_name VARCHAR(100) NOT NULL,
    currency   VARCHAR(3)   NOT NULL,
    balance    BIGINT       NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT ck_accounts_type CHECK (type IN ('CUSTOMER', 'SYSTEM')),
    CONSTRAINT ck_accounts_currency CHECK (currency ~ '^[A-Z]{3}$'),
    -- Last line of defence: even a bug in the application cannot overdraw a customer.
    CONSTRAINT ck_accounts_balance CHECK (type = 'SYSTEM' OR balance >= 0)
);

-- A system account is the "outside world". A deposit moves money from it to a customer,
-- so it goes negative and the sum of all balances in a currency always stays zero.
CREATE UNIQUE INDEX uq_accounts_system_currency ON accounts (currency) WHERE type = 'SYSTEM';

INSERT INTO accounts (id, type, owner_name, currency) VALUES
    (gen_random_uuid(), 'SYSTEM', 'External funds BYN', 'BYN'),
    (gen_random_uuid(), 'SYSTEM', 'External funds EUR', 'EUR'),
    (gen_random_uuid(), 'SYSTEM', 'External funds RUB', 'RUB'),
    (gen_random_uuid(), 'SYSTEM', 'External funds USD', 'USD');
