package com.example.ecomerce.controller;

import com.example.ecomerce.service.CategoryService;
import com.example.ecomerce.service.ProductService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.setup.MockMvcBuilders.standaloneSetup;

@ExtendWith(MockitoExtension.class)
class ApiEndpointsMvcTest {

    @Mock
    private CategoryService categoryService;

    @Mock
    private ProductService productService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        MockEnvironment environment = new MockEnvironment();
        environment.setActiveProfiles("test");
        mockMvc = standaloneSetup(
                new CategoryController(categoryService),
                new ProductController(productService),
                new ConfigInfoController(environment))
                .build();
    }

    @Test
    void categoryCreationRouteReturnsCreated() throws Exception {
        mockMvc.perform(post("/category")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Books\"}"))
                .andExpect(status().isCreated());
    }

    @Test
    void productCreationRouteAcceptsProductDto() throws Exception {
        mockMvc.perform(post("/products/add")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Notebook\",\"description\":\"Paper notebook\","
                                + "\"price\":12.5,\"stock\":4,\"category_id\":1}"))
                .andExpect(status().isOk())
                .andExpect(content().string(""));
    }

    @Test
    void apiProductCreationRouteAcceptsManualDiscount() throws Exception {
        mockMvc.perform(post("/api/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Notebook\",\"description\":\"Paper notebook\","
                                + "\"price\":12.5,\"stock\":4,\"category_id\":1,"
                                + "\"manualDiscountPercentage\":10}"))
                .andExpect(status().isOk())
                .andExpect(content().string(""));
    }

    @Test
    void apiProductListRouteReturnsProducts() throws Exception {
        when(productService.getAllProducts()).thenReturn(java.util.List.of());

        mockMvc.perform(get("/api/products"))
                .andExpect(status().isOk())
                .andExpect(content().json("[]"));

        verify(productService).getAllProducts();
    }

    @Test
    void apiProductSearchPassesSearchAndCategoryFilters() throws Exception {
        when(productService.getProducts("camera", 3L)).thenReturn(java.util.List.of());

        mockMvc.perform(get("/api/products")
                        .queryParam("search", "camera")
                        .queryParam("category_id", "3"))
                .andExpect(status().isOk())
                .andExpect(content().json("[]"));

        verify(productService).getProducts("camera", 3L);
    }

    @Test
    void apiProductUpdateAndDeleteRoutesReachTheService() throws Exception {
        mockMvc.perform(put("/api/products/7")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Notebook\",\"description\":\"Paper notebook\","
                                + "\"price\":12.5,\"stock\":4,\"category_id\":1,"
                                + "\"manualDiscountPercentage\":10}"))
                .andExpect(status().isOk());
        mockMvc.perform(delete("/api/products/7"))
                .andExpect(status().isOk());

        verify(productService).updateProduct(org.mockito.ArgumentMatchers.eq(7L),
                org.mockito.ArgumentMatchers.any());
        verify(productService).deleteProduct(7L);
    }

    @Test
    void configInfoRouteReturnsActiveProfile() throws Exception {
        mockMvc.perform(get("/api/config/info"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.activeProfile").value("test"));
    }
}
