package com.example.productapi;

import com.example.productapi.dto.ProductRequest;
import com.example.productapi.dto.ProductResponse;
import com.example.productapi.entity.Product;
import com.example.productapi.exception.ProductNotFoundException;
import com.example.productapi.messaging.ProductEventPublisher;
import com.example.productapi.repository.ProductRepository;
import com.example.productapi.service.ProductServiceImpl;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProductServiceTest {

    @Mock private ProductRepository productRepository;
    @Mock private ProductEventPublisher eventPublisher;
    @InjectMocks private ProductServiceImpl productService;

    private Product sampleProduct;
    private ProductRequest sampleRequest;

    @BeforeEach
    void setUp() {
        sampleProduct = Product.builder()
                .id(1L).name("Test Product").description("Desc")
                .price(new BigDecimal("99.99")).stockQuantity(10)
                .category("Electronics").active(true).createdBy("admin")
                .build();

        sampleRequest = ProductRequest.builder()
                .name("Test Product").description("Desc")
                .price(new BigDecimal("99.99")).stockQuantity(10)
                .category("Electronics")
                .build();
    }

    // ─── Create ──────────────────────────────────────────────────

    @Test
    @DisplayName("createProduct → saves entity and publishes event")
    void createProduct_success() {
        when(productRepository.save(any(Product.class))).thenReturn(sampleProduct);

        ProductResponse response = productService.createProduct(sampleRequest, "admin");

        assertThat(response.getName()).isEqualTo("Test Product");
        assertThat(response.getPrice()).isEqualTo(new BigDecimal("99.99"));
        verify(productRepository).save(any(Product.class));
        verify(eventPublisher).publishCreated(any(Product.class), eq("admin"));
    }

    // ─── Read ────────────────────────────────────────────────────

    @Test
    @DisplayName("getProductById → returns product when found")
    void getProductById_found() {
        when(productRepository.findById(1L)).thenReturn(Optional.of(sampleProduct));

        ProductResponse response = productService.getProductById(1L);

        assertThat(response.getId()).isEqualTo(1L);
        assertThat(response.getName()).isEqualTo("Test Product");
    }

    @Test
    @DisplayName("getProductById → throws ProductNotFoundException when not found")
    void getProductById_notFound() {
        when(productRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> productService.getProductById(99L))
                .isInstanceOf(ProductNotFoundException.class)
                .hasMessageContaining("99");
    }

    @Test
    @DisplayName("getProductById → throws ProductNotFoundException for inactive product")
    void getProductById_inactive() {
        sampleProduct.setActive(false);
        when(productRepository.findById(1L)).thenReturn(Optional.of(sampleProduct));

        assertThatThrownBy(() -> productService.getProductById(1L))
                .isInstanceOf(ProductNotFoundException.class);
    }

    @Test
    @DisplayName("getAllProducts → returns paginated results")
    void getAllProducts_paged() {
        Pageable pageable = PageRequest.of(0, 10);
        Page<Product> page = new PageImpl<>(List.of(sampleProduct), pageable, 1);
        when(productRepository.findByActiveTrue(pageable)).thenReturn(page);

        Page<ProductResponse> result = productService.getAllProducts(pageable);

        assertThat(result.getTotalElements()).isEqualTo(1);
        assertThat(result.getContent().get(0).getName()).isEqualTo("Test Product");
    }

    // ─── Update ──────────────────────────────────────────────────

    @Test
    @DisplayName("updateProduct → updates fields and publishes event")
    void updateProduct_success() {
        ProductRequest updateReq = ProductRequest.builder()
                .name("Updated").description("New desc")
                .price(new BigDecimal("149.99")).stockQuantity(20)
                .category("Electronics").build();

        when(productRepository.findById(1L)).thenReturn(Optional.of(sampleProduct));
        when(productRepository.save(any(Product.class))).thenAnswer(i -> i.getArgument(0));

        ProductResponse response = productService.updateProduct(1L, updateReq, "admin");

        assertThat(response.getName()).isEqualTo("Updated");
        assertThat(response.getPrice()).isEqualTo(new BigDecimal("149.99"));
        verify(eventPublisher).publishUpdated(any(Product.class), eq("admin"));
    }

    // ─── Delete ──────────────────────────────────────────────────

    @Test
    @DisplayName("deleteProduct → soft-deletes and publishes event")
    void deleteProduct_success() {
        when(productRepository.findById(1L)).thenReturn(Optional.of(sampleProduct));
        when(productRepository.save(any(Product.class))).thenReturn(sampleProduct);

        productService.deleteProduct(1L, "admin");

        assertThat(sampleProduct.isActive()).isFalse();
        verify(productRepository).save(sampleProduct);
        verify(eventPublisher).publishDeleted(any(Product.class), eq("admin"));
    }

    @Test
    @DisplayName("deleteProduct → throws when product not found")
    void deleteProduct_notFound() {
        when(productRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> productService.deleteProduct(99L, "admin"))
                .isInstanceOf(ProductNotFoundException.class);

        verify(productRepository, never()).save(any());
    }
}