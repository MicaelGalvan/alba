CREATE TABLE customers (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    name VARCHAR(255) NOT NULL,
    phone VARCHAR(50),
    default_address TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
