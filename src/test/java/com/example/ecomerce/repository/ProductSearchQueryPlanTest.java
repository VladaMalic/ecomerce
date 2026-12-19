package com.example.ecomerce.repository;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import static org.junit.jupiter.api.Assertions.assertTrue;

@Testcontainers(disabledWithoutDocker = true)
class ProductSearchQueryPlanTest {

    @Container
    private static final PostgreSQLContainer<?> POSTGRES =
            new PostgreSQLContainer<>("postgres:16-alpine")
                    .withDatabaseName("product_search_test")
                    .withUsername("test")
                    .withPassword("test");

    private static JdbcTemplate jdbc;

    @BeforeAll
    static void setUpDatabase() {
        DriverManagerDataSource dataSource = new DriverManagerDataSource(
                POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
        dataSource.setDriverClassName("org.postgresql.Driver");
        jdbc = new JdbcTemplate(dataSource);
        jdbc.execute("CREATE EXTENSION pg_trgm");
        jdbc.execute("""
                CREATE TABLE products (
                    id BIGINT PRIMARY KEY,
                    name TEXT NOT NULL,
                    category_id BIGINT NOT NULL
                )
                """);
        jdbc.execute("""
                INSERT INTO products (id, name, category_id)
                SELECT n,
                       CASE WHEN n % 20000 = 0
                            THEN 'UltraRareQuartzLamp'
                            ELSE 'Product item ' || n
                       END,
                       (n % 100) + 1
                FROM generate_series(1, 200000) AS n
                """);
        jdbc.execute("CREATE INDEX idx_products_name_trgm ON products USING GIN (name gin_trgm_ops)");
        jdbc.execute("ANALYZE products");
    }

    @Test
    void trigramIndexAppearsInTheExecutionPlanForLargeCatalogSearch() {
        Integer productCount = jdbc.queryForObject("SELECT count(*) FROM products", Integer.class);
        String executionPlan = jdbc.queryForObject(
                "EXPLAIN (FORMAT JSON) "
                        + "SELECT * FROM products WHERE name % 'UltraRareQuartzLamp'",
                (resultSet, rowNumber) -> resultSet.getObject(1).toString());

        assertTrue(productCount >= 200_000, "The plan must be checked against a large catalog");
        assertTrue(executionPlan.contains("idx_products_name_trgm"),
                () -> "Expected the trigram index in the actual PostgreSQL plan, got: " + executionPlan);
    }
}
