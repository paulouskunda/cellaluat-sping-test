package com.example.productapi.config;

import org.springframework.amqp.core.*;
import org.springframework.amqp.rabbit.config.SimpleRabbitListenerContainerFactory;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMQConfig {

    @Value("${app.rabbitmq.exchange}")
    private String exchange;

    @Value("${app.rabbitmq.queue.created}")
    private String createdQueue;

    @Value("${app.rabbitmq.queue.updated}")
    private String updatedQueue;

    @Value("${app.rabbitmq.queue.deleted}")
    private String deletedQueue;

    @Value("${app.rabbitmq.routing-key.created}")
    private String createdRoutingKey;

    @Value("${app.rabbitmq.routing-key.updated}")
    private String updatedRoutingKey;

    @Value("${app.rabbitmq.routing-key.deleted}")
    private String deletedRoutingKey;

    // ─── Exchange ────────────────────────────────────────────────
    @Bean
    public TopicExchange productExchange() {
        return ExchangeBuilder.topicExchange(exchange)
                .durable(true)
                .build();
    }

    // ─── Queues ──────────────────────────────────────────────────
    @Bean
    public Queue productCreatedQueue() {
        return QueueBuilder.durable(createdQueue).build();
    }

    @Bean
    public Queue productUpdatedQueue() {
        return QueueBuilder.durable(updatedQueue).build();
    }

    @Bean
    public Queue productDeletedQueue() {
        return QueueBuilder.durable(deletedQueue).build();
    }

    // ─── Bindings ────────────────────────────────────────────────
    @Bean
    public Binding createdBinding() {
        return BindingBuilder.bind(productCreatedQueue())
                .to(productExchange())
                .with(createdRoutingKey);
    }

    @Bean
    public Binding updatedBinding() {
        return BindingBuilder.bind(productUpdatedQueue())
                .to(productExchange())
                .with(updatedRoutingKey);
    }

    @Bean
    public Binding deletedBinding() {
        return BindingBuilder.bind(productDeletedQueue())
                .to(productExchange())
                .with(deletedRoutingKey);
    }

    // ─── Message Converter ───────────────────────────────────────
    @Bean
    public MessageConverter messageConverter() {
        return new Jackson2JsonMessageConverter();
    }

    @Bean
    public RabbitTemplate rabbitTemplate(ConnectionFactory connectionFactory) {
        RabbitTemplate template = new RabbitTemplate(connectionFactory);
        template.setMessageConverter(messageConverter());
        return template;
    }

    @Bean
    public SimpleRabbitListenerContainerFactory rabbitListenerContainerFactory(
            ConnectionFactory connectionFactory) {
        SimpleRabbitListenerContainerFactory factory = new SimpleRabbitListenerContainerFactory();
        factory.setConnectionFactory(connectionFactory);
        factory.setMessageConverter(messageConverter());
        factory.setConcurrentConsumers(2);
        factory.setMaxConcurrentConsumers(5);
        return factory;
    }
}