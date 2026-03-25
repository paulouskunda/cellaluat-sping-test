package com.example.productapi.config;

import com.example.productapi.entity.Product;
import com.example.productapi.entity.User;
import com.example.productapi.repository.ProductRepository;
import com.example.productapi.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Set;

@Component
@RequiredArgsConstructor
@Slf4j
public class DataInitializer implements CommandLineRunner {

    private final UserRepository userRepository;
    private final ProductRepository productRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) {
        seedUsers();
        seedProducts();
    }

    private void seedUsers() {
        if (!userRepository.existsByUsername("admin")) {
            userRepository.save(User.builder()
                    .username("admin")
                    .email("admin@example.com")
                    .password(passwordEncoder.encode("admin123"))
                    .roles(Set.of("ADMIN", "USER"))
                    .enabled(true)
                    .build());
            log.info("Seeded admin user  →  username: admin  |  password: admin123");
        }

        if (!userRepository.existsByUsername("user")) {
            userRepository.save(User.builder()
                    .username("user")
                    .email("user@example.com")
                    .password(passwordEncoder.encode("user123"))
                    .roles(Set.of("USER"))
                    .enabled(true)
                    .build());
            log.info("Seeded regular user  →  username: user  |  password: user123");
        }
    }

    private void seedProducts() {
        if (productRepository.count() == 0) {
            productRepository.saveAll(java.util.List.of(
                Product.builder().name("Laptop Pro X1").description("High-performance laptop")
                        .price(new BigDecimal("1299.99")).stockQuantity(50)
                        .category("Electronics").createdBy("admin").build(),
                Product.builder().name("Wireless Mouse").description("Ergonomic wireless mouse")
                        .price(new BigDecimal("29.99")).stockQuantity(200)
                        .category("Accessories").createdBy("admin").build(),
                Product.builder().name("USB-C Hub").description("7-in-1 USB-C hub")
                        .price(new BigDecimal("49.99")).stockQuantity(150)
                        .category("Accessories").createdBy("admin").build(),
                Product.builder().name("4K Monitor").description("27-inch 4K display")
                        .price(new BigDecimal("399.99")).stockQuantity(30)
                        .category("Electronics").createdBy("admin").build(),
                Product.builder().name("Mechanical Keyboard").description("RGB mechanical keyboard")
                        .price(new BigDecimal("89.99")).stockQuantity(75)
                        .category("Accessories").createdBy("admin").build()
            ));
            log.info("Seeded 5 sample products");
        }
    }
}