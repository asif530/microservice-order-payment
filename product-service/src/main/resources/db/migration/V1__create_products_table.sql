CREATE TABLE products (
    id              UUID                        PRIMARY KEY DEFAULT gen_random_uuid(),
    name            VARCHAR(255)                NOT NULL,
    description     TEXT,
    price           NUMERIC(10, 2)              NOT NULL,
    category        VARCHAR(100)                NOT NULL,
    sku             VARCHAR(100)                NOT NULL UNIQUE,
    stock_quantity  INTEGER                     NOT NULL DEFAULT 0 CHECK (stock_quantity >= 0),
    active          BOOLEAN                     NOT NULL DEFAULT TRUE,
    created_at      TIMESTAMP WITH TIME ZONE    NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMP WITH TIME ZONE    NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_products_category ON products (category);
CREATE INDEX idx_products_active   ON products (active);

-- Seed some demo products
INSERT INTO products (name, description, price, category, sku, stock_quantity)
VALUES
    ('Wireless Headphones Pro', 'Premium noise-cancelling wireless headphones', 199.99, 'Electronics', 'ELEC-WHP-001', 50),
    ('Running Shoes X1',        'Lightweight performance running shoes',         89.99, 'Footwear',    'FOOT-RS-001',  100),
    ('Coffee Maker Deluxe',     '12-cup programmable coffee maker',               49.99, 'Kitchen',     'KITCH-CM-001', 75),
    ('Yoga Mat Premium',        'Non-slip eco-friendly yoga mat',                 29.99, 'Sports',      'SPRT-YM-001',  200),
    ('Laptop Stand Adjustable', 'Ergonomic aluminium laptop stand',               39.99, 'Electronics', 'ELEC-LS-001',  150);
