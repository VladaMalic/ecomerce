package com.example.ecomerce.controller;

import com.example.ecomerce.dto.ProductCatalogResponse;
import com.example.ecomerce.dto.ProductDTO;
import com.example.ecomerce.service.ProductService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@Tag(name = "Products", description = "Managing products")
public class ProductController {

    //interaction between user and service
    private final ProductService productService;

    public ProductController(ProductService productService) {
        this.productService = productService;
    }

    @GetMapping({"/products/all", "/api/products"})
    @Operation(summary = "List of all products")
    @ApiResponse(responseCode = "200", description = "List returned successfully")
    public List<ProductCatalogResponse> getAllProducts(
            @RequestParam(name = "search", required = false) String search,
            @RequestParam(name = "category_id", required = false) Long categoryId) {
        if (search != null || categoryId != null) {
            return productService.getProducts(search, categoryId);
        }
        return productService.getAllProducts();
    }

    @GetMapping("/products/{id}")
    public ProductCatalogResponse getProductAPI(@PathVariable(name = "id") Long id){
        return productService.getProductDetails(id);
    }

    @DeleteMapping({"/products/delete/{id}", "/api/products/{id}"})
    @Operation(summary = "Deletes a product", security = @SecurityRequirement(name = "bearerAuth"))
    @ApiResponse(responseCode = "200", description = "The product was deleted")
    @ApiResponse(responseCode = "404", description = "The product does not exist")
    public void deleteProductAPI(@PathVariable(name = "id") Long id){
        productService.deleteProduct(id);
    }

    @PostMapping({"/products/add", "/api/products"})
    @Operation(summary = "Creates a new product", security = @SecurityRequirement(name = "bearerAuth"))
    @ApiResponse(responseCode = "200", description = "The new product was created")
    @ApiResponse(responseCode = "401", description = "Not authenticated")
    public void createProduct(@RequestBody ProductDTO dto){
        productService.createProduct(dto);
    }

    @PutMapping({"/products/{id}", "/api/products/{id}"})
    @Operation(summary = "Updates a product", security = @SecurityRequirement(name = "bearerAuth"))
    @ApiResponse(responseCode = "200", description = "The product was updated")
    @ApiResponse(responseCode = "404", description = "The product does not exist")
    public void updateProduct(@PathVariable Long id, @RequestBody ProductDTO dto) {
        productService.updateProduct(id, dto);
    }


}
