package com.example.productapi.messaging;

import com.example.productapi.dto.ProductEvent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

/**
 * Listens to product domain events from RabbitMQ.
 * In production this could trigger notifications, analytics, auditing, etc.
 */
@Component
@Slf4j
public class ProductEventConsumer {

    @RabbitListener(queues = "${app.rabbitmq.queue.created}",
                    containerFactory = "rabbitListenerContainerFactory")
    public void handleProductCreated(ProductEvent event) {
        log.info("[MQ-CONSUME] PRODUCT_CREATED | id={} name='{}' by={} traceId={}",
                event.getProductId(), event.getProductName(),
                event.getPerformedBy(), event.getTraceId());
        // TODO: send welcome email, update search index, trigger analytics, etc.
    }

    @RabbitListener(queues = "${app.rabbitmq.queue.updated}",
                    containerFactory = "rabbitListenerContainerFactory")
    public void handleProductUpdated(ProductEvent event) {
        log.info("[MQ-CONSUME] PRODUCT_UPDATED | id={} name='{}' by={} traceId={}",
                event.getProductId(), event.getProductName(),
                event.getPerformedBy(), event.getTraceId());
        // TODO: update search index, notify subscribers, etc.
    }

    @RabbitListener(queues = "${app.rabbitmq.queue.deleted}",
                    containerFactory = "rabbitListenerContainerFactory")
    public void handleProductDeleted(ProductEvent event) {
        log.info("[MQ-CONSUME] PRODUCT_DELETED | id={} name='{}' by={} traceId={}",
                event.getProductId(), event.getProductName(),
                event.getPerformedBy(), event.getTraceId());
        // TODO: remove from search index, notify dependent services, etc.
    }
}