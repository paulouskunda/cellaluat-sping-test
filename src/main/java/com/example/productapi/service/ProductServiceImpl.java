package com.example.productapi.service;

import com.example.productapi.config.RedisConfig;
import com.example.productapi.dto.ProductEvent;
import com.example.productapi.dto.ProductRequest;
import com.example.productapi.dto.ProductResponse;
import com.example.productapi.entity.Product;
import com.example.productapi.exception.ProductNotFoundException;
import com.example.productapi.messaging.ProductEventPublisher;
import com.example.productapi.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class ProductServiceImpl implements ProductService {

    private final ProductRepository productRepository;
    private final ProductEventPublisher eventPublisher;

    // ─── Create ──────────────────────────────────────────────────

    @Override
    @CacheEvict(value = {RedisConfig.PRODUCTS_CACHE, RedisConfig.PRODUCT_LIST_CACHE}, allEntries = true)
    public ProductResponse createProduct(ProductRequest request, String createdBy) {
        log.info("Creating product: {} by {}", request.getName(), createdBy);

        Product product = Product.builder()
                .name(request.getName())
                .description(request.getDescription())
                .price(request.getPrice())
                .stockQuantity(request.getStockQuantity())
                .category(request.getCategory())
                .createdBy(createdBy)
                .active(true)
                .build();

        Product saved = productRepository.save(product);
        log.info("Product created with id: {}", saved.getId());

        // Async: publish event to RabbitMQ
        eventPublisher.publishCreated(saved, createdBy);

        return mapToResponse(saved);
    }

    // ─── Read ────────────────────────────────────────────────────

    @Override
    @Cacheable(value = RedisConfig.PRODUCT_CACHE, key = "#id", unless = "#result == null")
    @Transactional(readOnly = true)
    public ProductResponse getProductById(Long id) {
        log.debug("Fetching product id: {} (cache miss)", id);
        Product product = findActiveProduct(id);
        return mapToResponse(product);
    }

    @Override
    @Cacheable(value = RedisConfig.PRODUCTS_CACHE,
               key = "'page-' + #pageable.pageNumber + '-size-' + #pageable.pageSize")
    @Transactional(readOnly = true)
    public Page<ProductResponse> getAllProducts(Pageable pageable) {
        log.debug("Fetching all products page={} size={} (cache miss)",
                pageable.getPageNumber(), pageable.getPageSize());
        return productRepository.findByActiveTrue(pageable).map(this::mapToResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ProductResponse> searchProducts(String name, String category,
                                                 BigDecimal minPrice, BigDecimal maxPrice,
                                                 Pageable pageable) {
        return productRepository
                .searchProducts(name, category, minPrice, maxPrice, pageable)
                .map(this::mapToResponse);
    }

    // ─── Update ──────────────────────────────────────────────────

    @Override
    @Caching(evict = {
        @CacheEvict(value = RedisConfig.PRODUCT_CACHE,      key = "#id"),
        @CacheEvict(value = RedisConfig.PRODUCTS_CACHE,     allEntries = true),
        @CacheEvict(value = RedisConfig.PRODUCT_LIST_CACHE, allEntries = true)
    })
    public ProductResponse updateProduct(Long id, ProductRequest request, String updatedBy) {
        log.info("Updating product id: {} by {}", id, updatedBy);

        Product product = findActiveProduct(id);
        product.setName(request.getName());
        product.setDescription(request.getDescription());
        product.setPrice(request.getPrice());
        product.setStockQuantity(request.getStockQuantity());
        product.setCategory(request.getCategory());

        Product updated = productRepository.save(product);
        log.info("Product id: {} updated successfully", id);

        eventPublisher.publishUpdated(updated, updatedBy);

        return mapToResponse(updated);
    }

    // ─── Delete ──────────────────────────────────────────────────

    @Override
    @Caching(evict = {
        @CacheEvict(value = RedisConfig.PRODUCT_CACHE,      key = "#id"),
        @CacheEvict(value = RedisConfig.PRODUCTS_CACHE,     allEntries = true),
        @CacheEvict(value = RedisConfig.PRODUCT_LIST_CACHE, allEntries = true)
    })
    public void deleteProduct(Long id, String deletedBy) {
        log.info("Soft-deleting product id: {} by {}", id, deletedBy);

        Product product = findActiveProduct(id);
        product.setActive(false);   // soft delete — preserves audit trail
        productRepository.save(product);

        log.info("Product id: {} marked inactive", id);
        eventPublisher.publishDeleted(product, deletedBy);
    }

    // ─── Helpers ─────────────────────────────────────────────────

    private Product findActiveProduct(Long id) {
        return productRepository.findById(id)
                .filter(Product::isActive)
                .orElseThrow(() -> new ProductNotFoundException(
                        "Product not found with id: " + id));
    }

    private ProductResponse mapToResponse(Product p) {
        return ProductResponse.builder()
                .id(p.getId())
                .name(p.getName())
                .description(p.getDescription())
                .price(p.getPrice())
                .stockQuantity(p.getStockQuantity())
                .category(p.getCategory())
                .active(p.isActive())
                .createdAt(p.getCreatedAt())
                .updatedAt(p.getUpdatedAt())
                .createdBy(p.getCreatedBy())
                .build();
    }
}