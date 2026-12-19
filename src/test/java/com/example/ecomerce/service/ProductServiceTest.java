package com.example.ecomerce.service;

import com.example.ecomerce.dto.ProductCatalogResponse;
import com.example.ecomerce.dto.ProductDTO;
import com.example.ecomerce.model.Product;
import com.example.ecomerce.repository.ProductRepository;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ProductServiceTest {

    private final ProductRepository productRepository = mock(ProductRepository.class);
    private final DiscountService discountService = mock(DiscountService.class);
    private final ProductService productService = new ProductService(productRepository, discountService);

    @Test
    void getAllProductsUsesFindAllQuery() {
        when(productRepository.findAll()).thenReturn(List.of());

        assertEquals(List.of(), productService.getAllProducts());

        verify(productRepository).findAll();
        verify(productRepository, never()).findById(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void getAllProductsMapsFinalPriceFromDiscountService() {
        Product product = product();
        when(productRepository.findAll()).thenReturn(List.of(product));
        when(discountService.getDiscount(product)).thenReturn(
                new DiscountService.Discount(
                        BigDecimal.valueOf(100),
                        BigDecimal.valueOf(85),
                        BigDecimal.valueOf(15)));

        ProductCatalogResponse response = productService.getAllProducts().getFirst();

        assertEquals(BigDecimal.valueOf(85), response.price());
        assertEquals(BigDecimal.valueOf(100), response.originalPrice());
        assertEquals(BigDecimal.valueOf(15), response.discountPercentage());
        verify(discountService).getDiscount(product);
    }

    @Test
    void getProductDetailsUsesFindByIdQueryAndDiscountPrice() {
        Product product = product();
        when(productRepository.findById(7L)).thenReturn(Optional.of(product));
        when(discountService.getDiscount(product)).thenReturn(
                new DiscountService.Discount(
                        BigDecimal.valueOf(100),
                        BigDecimal.valueOf(80),
                        BigDecimal.valueOf(20)));

        ProductCatalogResponse response = productService.getProductDetails(7L);

        assertEquals(BigDecimal.valueOf(80), response.price());
        verify(productRepository).findById(7L);
        verify(productRepository, never()).findAll();
        verify(discountService).getDiscount(product);
    }

    @Test
    void getProductDetailsMapsProductFieldsToCatalogResponse() {
        Product product = product();
        when(productRepository.findById(7L)).thenReturn(Optional.of(product));
        when(discountService.getDiscount(product)).thenReturn(
                new DiscountService.Discount(
                        BigDecimal.valueOf(100),
                        BigDecimal.valueOf(100),
                        BigDecimal.ZERO));

        ProductCatalogResponse response = productService.getProductDetails(7L);

        assertEquals(7L, response.id());
        assertEquals("Camera", response.name());
        assertEquals("Digital camera", response.description());
        assertEquals(3, response.stock());
        assertEquals(2L, response.category_id());
        assertEquals(product.getDate(), response.date());
    }

    @Test
    void getProductDetailsThrowsWhenProductDoesNotExist() {
        when(productRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(ResponseStatusException.class, () -> productService.getProductDetails(99L));

        verify(discountService, never()).getDiscount(org.mockito.ArgumentMatchers.any(Product.class));
    }

    @Test
    void getAllProductsDoesNotApplyDiscountWhenThereAreNoProducts() {
        when(productRepository.findAll()).thenReturn(List.of());

        assertEquals(List.of(), productService.getAllProducts());

        verify(discountService, never()).getDiscount(org.mockito.ArgumentMatchers.any(Product.class));
    }

    @Test
    void getProductsUsesTrigramSearchWithCategoryAndTrimmedTerm() {
        Product product = product();
        when(productRepository.searchByName("camera", 2L)).thenReturn(List.of(product));
        when(discountService.getDiscount(product)).thenReturn(
                new DiscountService.Discount(
                        BigDecimal.valueOf(100),
                        BigDecimal.valueOf(100),
                        BigDecimal.ZERO));

        assertEquals(7L, productService.getProducts(" camera ", 2L).getFirst().id());

        verify(productRepository).searchByName("camera", 2L);
        verify(productRepository, never()).findAll();
    }

    @Test
    void getProductsCanFilterByCategoryWithoutSearch() {
        when(productRepository.findAllByCategoryId(2L)).thenReturn(List.of());

        assertEquals(List.of(), productService.getProducts(null, 2L));

        verify(productRepository).findAllByCategoryId(2L);
        verify(productRepository, never()).searchByName(
                org.mockito.ArgumentMatchers.anyString(),
                org.mockito.ArgumentMatchers.any());
    }

    @Test
    void createProductPersistsManualDiscountPercentage() {
        ProductDTO dto = new ProductDTO();
        dto.setName("Camera");
        dto.setDescription("Digital camera");
        dto.setPrice(100);
        dto.setStock(3);
        dto.setCategory_id(2);
        dto.setManualDiscountPercentage(BigDecimal.valueOf(20));

        productService.createProduct(dto);

        org.mockito.ArgumentCaptor<Product> captor = org.mockito.ArgumentCaptor.forClass(Product.class);
        verify(productRepository).save(captor.capture());
        assertEquals(BigDecimal.valueOf(20), captor.getValue().getManualDiscountPercentage());
    }

    @Test
    void createProductRejectsManualDiscountAboveOneHundredPercent() {
        ProductDTO dto = new ProductDTO();
        dto.setManualDiscountPercentage(BigDecimal.valueOf(100.01));

        assertThrows(ResponseStatusException.class, () -> productService.createProduct(dto));

        verify(productRepository, never()).save(org.mockito.ArgumentMatchers.any(Product.class));
    }

    @Test
    void updateProductPersistsTheManualDiscount() {
        Product current = product();
        when(productRepository.findById(7L)).thenReturn(Optional.of(current));
        ProductDTO dto = new ProductDTO();
        dto.setManualDiscountPercentage(BigDecimal.valueOf(18));

        productService.updateProduct(7L, dto);

        assertEquals(BigDecimal.valueOf(18), current.getManualDiscountPercentage());
        verify(productRepository).save(current);
    }

    @Test
    void updateProductRejectsNegativeManualDiscountBeforeLookup() {
        ProductDTO dto = new ProductDTO();
        dto.setManualDiscountPercentage(BigDecimal.valueOf(-1));

        assertThrows(ResponseStatusException.class, () -> productService.updateProduct(7L, dto));

        verify(productRepository, never()).findById(7L);
    }

    private Product product() {
        Product product = new Product();
        product.setId(7L);
        product.setName("Camera");
        product.setDescription("Digital camera");
        product.setPrice(100);
        product.setStock(3);
        product.setCategory_id(2L);
        product.setDate(Timestamp.valueOf("2026-01-01 10:00:00"));
        return product;
    }
}
