package com.example.ecomerce.repository;

import com.example.ecomerce.model.Product;
import com.example.ecomerce.service.ProductService;
import org.junit.jupiter.api.Test;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.jpa.repository.EntityGraph;

import java.lang.reflect.Method;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProductNPlusOneTest {

    @Test
    void listMethodsDeclareCategoryEntityGraph() throws Exception {
        Method findAll = ProductRepository.class.getMethod("findAll");
        Method findByCategory = ProductRepository.class
                .getMethod("findAllByCategoryId", Long.class);
        Method search = ProductRepository.class
                .getMethod("searchByName", String.class, Long.class);

        assertTrue(findAll.isAnnotationPresent(EntityGraph.class));
        assertTrue(findByCategory.isAnnotationPresent(EntityGraph.class));
        assertTrue(search.isAnnotationPresent(EntityGraph.class));
        assertEquals("category",
                findAll.getAnnotation(EntityGraph.class).attributePaths()[0]);
    }

    @Test
    void productDetailHasItsOwnRedisCacheKey() throws Exception {
        Method getProductDetails = ProductService.class
                .getMethod("getProductDetails", Long.class);
        Cacheable cacheable = getProductDetails.getAnnotation(Cacheable.class);

        assertTrue(cacheable != null);
        assertEquals(1, cacheable.value().length);
        assertEquals("products", cacheable.value()[0]);
        assertTrue(List.of(cacheable.key()).contains("'detail:' + #id"));
    }
}
