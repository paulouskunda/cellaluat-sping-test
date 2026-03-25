package com.example.productapi.service;

import com.example.productapi.dto.ProductRequest;
import com.example.productapi.dto.ProductResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;

public interface ProductService {

    ProductResponse createProduct(ProductRequest request, String createdBy);

    ProductResponse getProductById(Long id);

    Page<ProductResponse> getAllProducts(Pageable pageable);

    Page<ProductResponse> searchProducts(String name, String category,
                                          BigDecimal minPrice, BigDecimal maxPrice,
                                          Pageable pageable);

    ProductResponse updateProduct(Long id, ProductRequest request, String updatedBy);

    void deleteProduct(Long id, String deletedBy);
}