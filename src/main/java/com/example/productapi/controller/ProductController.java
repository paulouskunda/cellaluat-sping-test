package com.example.productapi.controller;

import com.example.productapi.dto.*;
import com.example.productapi.service.ProductService;
import io.micrometer.tracing.Span;
import io.micrometer.tracing.Tracer;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.*;
import org.springframework.http.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.net.URI;

@RestController
@RequestMapping("/api/products")
@RequiredArgsConstructor
@Slf4j
public class ProductController {

    private final ProductService productService;
    private final Tracer tracer;

    // ─── CREATE ──────────────────────────────────────────────────

    /**
     * POST /api/products
     * Requires ADMIN role.
     */
    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<ProductResponse>> createProduct(
            @Valid @RequestBody ProductRequest request,
            Authentication authentication) {

        String username = authentication.getName();
        ProductResponse product = productService.createProduct(request, username);

        URI location = URI.create("/api/products/" + product.getId());
        return ResponseEntity.created(location)
                .body(enriched(ApiResponse.success(product, "Product created successfully")));
    }

    // ─── READ ────────────────────────────────────────────────────

    /**
     * GET /api/products/{id}
     * Cached in Redis. Requires USER or ADMIN.
     */
    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    public ResponseEntity<ApiResponse<ProductResponse>> getProduct(@PathVariable Long id) {
        ProductResponse product = productService.getProductById(id);
        return ResponseEntity.ok(enriched(ApiResponse.success(product, "Product retrieved")));
    }

    /**
     * GET /api/products?page=0&size=10&sort=name,asc
     * Paginated + cached.
     */
    @GetMapping
    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    public ResponseEntity<ApiResponse<Page<ProductResponse>>> getAllProducts(
            @RequestParam(defaultValue = "0")  int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "id") String sortBy,
            @RequestParam(defaultValue = "asc") String direction) {

        Sort sort = direction.equalsIgnoreCase("desc")
                ? Sort.by(sortBy).descending()
                : Sort.by(sortBy).ascending();

        Pageable pageable = PageRequest.of(page, size, sort);
        Page<ProductResponse> products = productService.getAllProducts(pageable);
        return ResponseEntity.ok(enriched(ApiResponse.success(products, "Products retrieved")));
    }

    /**
     * GET /api/products/search?name=&category=&minPrice=&maxPrice=
     */
    @GetMapping("/search")
    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    public ResponseEntity<ApiResponse<Page<ProductResponse>>> searchProducts(
            @RequestParam(required = false) String name,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) BigDecimal minPrice,
            @RequestParam(required = false) BigDecimal maxPrice,
            @RequestParam(defaultValue = "0")  int page,
            @RequestParam(defaultValue = "10") int size) {

        Pageable pageable = PageRequest.of(page, size);
        Page<ProductResponse> result = productService.searchProducts(
                name, category, minPrice, maxPrice, pageable);
        return ResponseEntity.ok(enriched(ApiResponse.success(result, "Search results")));
    }

    // ─── UPDATE ──────────────────────────────────────────────────

    /**
     * PUT /api/products/{id}
     * Requires ADMIN role. Evicts related caches.
     */
    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<ProductResponse>> updateProduct(
            @PathVariable Long id,
            @Valid @RequestBody ProductRequest request,
            Authentication authentication) {

        String username = authentication.getName();
        ProductResponse updated = productService.updateProduct(id, request, username);
        return ResponseEntity.ok(enriched(ApiResponse.success(updated, "Product updated successfully")));
    }

    // ─── DELETE ──────────────────────────────────────────────────

    /**
     * DELETE /api/products/{id}
     * Soft-delete. Requires ADMIN role.
     */
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Void>> deleteProduct(
            @PathVariable Long id,
            Authentication authentication) {

        String username = authentication.getName();
        productService.deleteProduct(id, username);
        return ResponseEntity.ok(enriched(ApiResponse.success(null, "Product deleted successfully")));
    }

    // ─── Helpers ─────────────────────────────────────────────────

    private <T> ApiResponse<T> enriched(ApiResponse<T> response) {
        Span span = tracer.currentSpan();
        if (span != null) {
            response.setTraceId(span.context().traceId());
            response.setSpanId(span.context().spanId());
        }
        return response;
    }
}