package com.example.productapi.dto;

import lombok.*;

import java.io.Serializable;
import java.time.LocalDateTime;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class ProductEvent implements Serializable {

    private static final long serialVersionUID = 1L;

    public enum EventType { CREATED, UPDATED, DELETED }

    private EventType eventType;
    private Long productId;
    private String productName;
    private String performedBy;

    @Builder.Default
    private LocalDateTime occurredAt = LocalDateTime.now();

    private String traceId;
    private String spanId;
}