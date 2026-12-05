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

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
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
    void configInfoRouteReturnsActiveProfile() throws Exception {
        mockMvc.perform(get("/api/config/info"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.activeProfile").value("test"));
    }
}
