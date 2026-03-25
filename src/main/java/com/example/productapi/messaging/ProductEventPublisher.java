package com.example.productapi.messaging;

import com.example.productapi.dto.ProductEvent;
import com.example.productapi.entity.Product;
import io.micrometer.tracing.Span;
import io.micrometer.tracing.Tracer;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class ProductEventPublisher {

    private final RabbitTemplate rabbitTemplate;
    private final Tracer tracer;

    @Value("${app.rabbitmq.exchange}")
    private String exchange;

    @Value("${app.rabbitmq.routing-key.created}")
    private String createdRoutingKey;

    @Value("${app.rabbitmq.routing-key.updated}")
    private String updatedRoutingKey;

    @Value("${app.rabbitmq.routing-key.deleted}")
    private String deletedRoutingKey;

    @Async
    public void publishCreated(Product product, String performedBy) {
        publish(buildEvent(product, ProductEvent.EventType.CREATED, performedBy), createdRoutingKey);
    }

    @Async
    public void publishUpdated(Product product, String performedBy) {
        publish(buildEvent(product, ProductEvent.EventType.UPDATED, performedBy), updatedRoutingKey);
    }

    @Async
    public void publishDeleted(Product product, String performedBy) {
        publish(buildEvent(product, ProductEvent.EventType.DELETED, performedBy), deletedRoutingKey);
    }

    private void publish(ProductEvent event, String routingKey) {
        try {
            rabbitTemplate.convertAndSend(exchange, routingKey, event);
            log.info("[MQ-PUBLISH] event={} productId={} routingKey={} traceId={}",
                    event.getEventType(), event.getProductId(), routingKey, event.getTraceId());
        } catch (Exception ex) {
            log.error("[MQ-PUBLISH-ERROR] Failed to publish event for productId={}: {}",
                    event.getProductId(), ex.getMessage(), ex);
        }
    }

    private ProductEvent buildEvent(Product product, ProductEvent.EventType type, String performedBy) {
        Span currentSpan = tracer.currentSpan();
        String traceId = currentSpan != null ? currentSpan.context().traceId() : "N/A";
        String spanId  = currentSpan != null ? currentSpan.context().spanId()  : "N/A";

        return ProductEvent.builder()
                .eventType(type)
                .productId(product.getId())
                .productName(product.getName())
                .performedBy(performedBy)
                .traceId(traceId)
                .spanId(spanId)
                .build();
    }
}