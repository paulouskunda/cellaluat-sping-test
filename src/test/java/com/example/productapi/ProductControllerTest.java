package com.example.productapi;

import com.example.productapi.dto.ProductRequest;
import com.example.productapi.dto.ProductResponse;
import com.example.productapi.service.ProductService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.data.domain.*;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class ProductControllerTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @MockBean  private ProductService productService;

    private ProductResponse sampleResponse;
    private ProductRequest  sampleRequest;

    @BeforeEach
    void setUp() {
        sampleResponse = ProductResponse.builder()
                .id(1L).name("Laptop").description("Fast laptop")
                .price(new BigDecimal("999.99")).stockQuantity(25)
                .category("Electronics").active(true).createdBy("admin")
                .build();

        sampleRequest = ProductRequest.builder()
                .name("Laptop").description("Fast laptop")
                .price(new BigDecimal("999.99")).stockQuantity(25)
                .category("Electronics")
                .build();
    }

    // ─── GET /api/products ────────────────────────────────────────

    @Test
    @WithMockUser(roles = "USER")
    @DisplayName("GET /api/products → 200 with page")
    void getAllProducts_200() throws Exception {
        Page<ProductResponse> page = new PageImpl<>(new ArrayList<>(List.of(sampleResponse)), PageRequest.of(0, 10), 1);
        when(productService.getAllProducts(any(Pageable.class))).thenReturn(page);

        mockMvc.perform(get("/api/products"))
               .andExpect(status().isOk())
               .andExpect(jsonPath("$.success").value(true))
               .andExpect(jsonPath("$.data.content[0].name").value("Laptop"));
    }

    @Test
    @DisplayName("GET /api/products → 401 without auth")
    void getAllProducts_401() throws Exception {
        mockMvc.perform(get("/api/products"))
               .andExpect(status().isForbidden());
    }

    // ─── GET /api/products/{id} ───────────────────────────────────

    @Test
    @WithMockUser(roles = "USER")
    @DisplayName("GET /api/products/1 → 200")
    void getProductById_200() throws Exception {
        when(productService.getProductById(1L)).thenReturn(sampleResponse);

        mockMvc.perform(get("/api/products/1"))
               .andExpect(status().isOk())
               .andExpect(jsonPath("$.data.id").value(1))
               .andExpect(jsonPath("$.data.price").value(999.99));
    }

    // ─── POST /api/products ───────────────────────────────────────

    @Test
    @WithMockUser(roles = "ADMIN", username = "admin")
    @DisplayName("POST /api/products → 201 for ADMIN")
    void createProduct_201() throws Exception {
        when(productService.createProduct(any(ProductRequest.class), anyString()))
                .thenReturn(sampleResponse);

        mockMvc.perform(post("/api/products")
                   .contentType(MediaType.APPLICATION_JSON)
                   .content(objectMapper.writeValueAsString(sampleRequest)))
               .andExpect(status().isCreated())
               .andExpect(jsonPath("$.data.name").value("Laptop"));
    }

    @Test
    @WithMockUser(roles = "USER")
    @DisplayName("POST /api/products → 403 for USER")
    void createProduct_403() throws Exception {
        mockMvc.perform(post("/api/products")
                   .contentType(MediaType.APPLICATION_JSON)
                   .content(objectMapper.writeValueAsString(sampleRequest)))
               .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "ADMIN", username = "admin")
    @DisplayName("POST /api/products → 400 for invalid body")
    void createProduct_400() throws Exception {
        ProductRequest bad = ProductRequest.builder().name("").build(); // missing required fields

        mockMvc.perform(post("/api/products")
                   .contentType(MediaType.APPLICATION_JSON)
                   .content(objectMapper.writeValueAsString(bad)))
               .andExpect(status().isBadRequest());
    }

    // ─── PUT /api/products/{id} ───────────────────────────────────

    @Test
    @WithMockUser(roles = "ADMIN", username = "admin")
    @DisplayName("PUT /api/products/1 → 200 for ADMIN")
    void updateProduct_200() throws Exception {
        when(productService.updateProduct(eq(1L), any(ProductRequest.class), anyString()))
                .thenReturn(sampleResponse);

        mockMvc.perform(put("/api/products/1")
                   .contentType(MediaType.APPLICATION_JSON)
                   .content(objectMapper.writeValueAsString(sampleRequest)))
               .andExpect(status().isOk())
               .andExpect(jsonPath("$.success").value(true));
    }

    // ─── DELETE /api/products/{id} ────────────────────────────────

    @Test
    @WithMockUser(roles = "ADMIN", username = "admin")
    @DisplayName("DELETE /api/products/1 → 200 for ADMIN")
    void deleteProduct_200() throws Exception {
        doNothing().when(productService).deleteProduct(1L, "admin");

        mockMvc.perform(delete("/api/products/1"))
               .andExpect(status().isOk())
               .andExpect(jsonPath("$.message").value("Product deleted successfully"));
    }
}