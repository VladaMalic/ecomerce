package com.example.ecomerce.repository;

import com.example.ecomerce.model.Product;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ProductRepository extends JpaRepository<Product, Long> {

    @Override
    @EntityGraph(attributePaths = "category")
    List<Product> findAll();

    @Override
    @EntityGraph(attributePaths = "category")
    java.util.Optional<Product> findById(Long id);

    @EntityGraph(attributePaths = "category")
    @Query(value = """
            SELECT p.*
            FROM products p
            WHERE p.name % :search
              AND (:categoryId IS NULL OR p.category_id = :categoryId)
            ORDER BY similarity(p.name, :search) DESC
            """, nativeQuery = true)
    List<Product> searchByName(
            @Param("search") String search,
            @Param("categoryId") Long categoryId);

    @EntityGraph(attributePaths = "category")
    @Query(value = "SELECT * FROM products WHERE category_id = :categoryId", nativeQuery = true)
    List<Product> findAllByCategoryId(@Param("categoryId") Long categoryId);
}
