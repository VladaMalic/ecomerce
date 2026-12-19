CREATE EXTENSION IF NOT EXISTS pg_trgm;

CREATE TABLE IF NOT EXISTS products (
    id BIGINT PRIMARY KEY,
    name TEXT NOT NULL,
    category_id BIGINT NOT NULL,
    price NUMERIC(10, 2) NOT NULL DEFAULT 0
);

INSERT INTO products (id, name, category_id)
SELECT n,
       CASE WHEN n % 20000 = 0
            THEN 'UltraRareQuartzLamp'
            ELSE 'Product item ' || n
       END,
       (n % 100) + 1
FROM generate_series(1, 200000) AS n
WHERE NOT EXISTS (SELECT 1 FROM products);

ANALYZE products;
