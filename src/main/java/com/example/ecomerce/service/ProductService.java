package com.example.ecomerce.service;

import com.example.ecomerce.dto.ProductCatalogResponse;
import com.example.ecomerce.dto.ProductDTO;
import com.example.ecomerce.model.Product;
import com.example.ecomerce.repository.ProductRepository;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.util.List;

@Service

public class ProductService {
    //CRUD

    private final ProductRepository productRep;
    private final DiscountService discountService;

    public ProductService(ProductRepository productRep, DiscountService discountService) {
        this.productRep = productRep;
        this.discountService = discountService;
    }
    @CacheEvict(value = "products", allEntries = true)
    public void createProduct(ProductDTO product) {
        validateManualDiscount(product.getManualDiscountPercentage());
        Product toSave = new Product();
        toSave.setName(product.getName());
        toSave.setDescription(product.getDescription());
        toSave.setPrice(product.getPrice());
        toSave.setStock(product.getStock());
        toSave.setCategory_id(product.getCategory_id());
        toSave.setManualDiscountPercentage(product.getManualDiscountPercentage());
        toSave.setDate(new Timestamp(System.currentTimeMillis()));

        productRep.save(toSave);
    }

    public Product getProductById(Long id) {
        return productRep.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Product not found: " + id));
    }

    @CacheEvict(value = "products", allEntries = true)
    public void deleteProduct(Long id) {
        Product product = getProductById(id);
        productRep.delete(product);
    }

    @Cacheable("products")
    public List<ProductCatalogResponse> getAllProducts(){
        return productRep.findAll().stream()
                .map(this::toCatalogResponse)
                .toList();
    }

    @Cacheable(
            value = "products",
            key = "'search:' + (#search == null ? 'all' : #search.trim()) + ':category:' + (#categoryId == null ? 'all' : #categoryId)")
    public List<ProductCatalogResponse> getProducts(String search, Long categoryId) {
        String normalizedSearch = search == null ? null : search.trim();
        List<Product> products;
        if (normalizedSearch == null || normalizedSearch.isEmpty()) {
            products = categoryId == null
                    ? productRep.findAll()
                    : productRep.findAllByCategoryId(categoryId);
        } else {
            products = productRep.searchByName(normalizedSearch, categoryId);
        }
        return products.stream().map(this::toCatalogResponse).toList();
    }

    @Cacheable(value = "products", key = "'detail:' + #id")
    public ProductCatalogResponse getProductDetails(Long id) {
        return toCatalogResponse(getProductById(id));
    }

    @CacheEvict(value = "products", allEntries = true)
    public void updateProduct(Long id, ProductDTO productDto) {
        validateManualDiscount(productDto.getManualDiscountPercentage());
        Product current = getProductById(id);
        current.setName(productDto.getName());
        current.setDescription(productDto.getDescription());
        current.setPrice(productDto.getPrice());
        current.setStock(productDto.getStock());
        current.setCategory_id(productDto.getCategory_id());
        current.setManualDiscountPercentage(productDto.getManualDiscountPercentage());
        productRep.save(current);
    }

    private void validateManualDiscount(BigDecimal percentage) {
        if (percentage == null
                || percentage.signum() < 0
                || percentage.compareTo(BigDecimal.valueOf(100)) > 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Manual discount percentage must be between 0 and 100");
        }
    }

    private ProductCatalogResponse toCatalogResponse(Product product) {
        DiscountService.Discount discount = discountService.getDiscount(product);
        return new ProductCatalogResponse(
                product.getId(),
                product.getName(),
                product.getDescription(),
                discount.price(),
                discount.originalPrice(),
                discount.discountPercentage(),
                product.getStock(),
                product.getCategory_id(),
                product.getManualDiscountPercentage(),
                product.getDate());
    }

}
