# Lesson 12: PostgreSQL trigram search

Run `setup.sql` in a dedicated PostgreSQL practice database. It creates
200,000 products, with ten rare-name matches and category IDs from 1 to 100.
The loader only inserts rows when the table is empty, so use a fresh database
for repeatable measurements. `pg_trgm` is enabled here for similarity queries;
the application index is installed separately using
`src/main/resources/db/indexes/products-name-trgm.sql`.

Run the four steps in order, recording each `Execution Time` and plan node.
Exact timings depend on PostgreSQL, hardware, and cache state.

## 1. Selective and common-name searches before the index

Do not create `idx_products_name_trgm` yet. Both plans should be sequential
scans. Record the common-name query now so it can be compared after indexing.

```sql
EXPLAIN (ANALYZE, BUFFERS)
SELECT * FROM products WHERE name % 'UltraRareQuartzLamp';

EXPLAIN (ANALYZE, BUFFERS)
SELECT * FROM products WHERE name ILIKE '%Product%';
```

## 2. Add the trigram index

```sql
CREATE INDEX idx_products_name_trgm
    ON products USING GIN (name gin_trgm_ops);
ANALYZE products;
```

## 3. Compare selective and category-filtered search

The selective query should now show a bitmap index scan using
`idx_products_name_trgm`. The second query combines that trigram condition
with the existing-style category filter; PostgreSQL may apply the category
condition as a filter after using the trigram index.

```sql
EXPLAIN (ANALYZE, BUFFERS)
SELECT * FROM products WHERE name % 'UltraRareQuartzLamp';

EXPLAIN (ANALYZE, BUFFERS)
SELECT * FROM products
WHERE name % 'UltraRareQuartzLamp' AND category_id = 1;
```

## 4. An honest case where the index does not help

This common-name substring returns almost the entire table. Although trigram
GIN can support `ILIKE`, PostgreSQL should prefer a sequential scan when
fetching nearly every row costs more through the index. Compare both plans;
the index is not a promise that every search is faster.

```sql
EXPLAIN (ANALYZE, BUFFERS)
SELECT * FROM products WHERE name ILIKE '%Product%';
```

Compare this plan with the common-name baseline from step 1. The planner makes
the final choice based on statistics and the data distribution.
