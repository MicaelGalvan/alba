CREATE TABLE customers (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name VARCHAR(255) NOT NULL,
    phone VARCHAR(50),
    default_address TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
