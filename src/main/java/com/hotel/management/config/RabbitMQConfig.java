package com.hotel.management.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@Slf4j
public class RabbitMQConfig {

    // ==================== Exchange ====================
    @Bean
    public TopicExchange hotelExchange() {
        return new TopicExchange("hotel.exchange", true, false);
    }

    // ==================== Queues ====================
    @Bean
    public Queue reservationQueue() {
        return QueueBuilder.durable("hotel.reservation.queue").build();
    }

    @Bean
    public Queue roomQueue() {
        return QueueBuilder.durable("hotel.room.queue").build();
    }

    @Bean
    public Queue ledgerQueue() {
        return QueueBuilder.durable("hotel.ledger.queue").build();
    }

    @Bean
    public Queue auditQueue() {
        return QueueBuilder.durable("hotel.audit.queue").build();
    }

    // ==================== Bindings ====================
    @Bean
    public Binding reservationCreatedBinding() {
        return BindingBuilder.bind(reservationQueue()).to(hotelExchange())
                .with("hotel.reservation.created");
    }

    @Bean
    public Binding reservationCancelledBinding() {
        return BindingBuilder.bind(reservationQueue()).to(hotelExchange())
                .with("hotel.reservation.cancelled");
    }

    @Bean
    public Binding roomBinding() {
        return BindingBuilder.bind(roomQueue()).to(hotelExchange())
                .with("hotel.room.status.changed");
    }

    @Bean
    public Binding ledgerCheckinBinding() {
        return BindingBuilder.bind(ledgerQueue()).to(hotelExchange())
                .with("hotel.ledger.checkin");
    }

    @Bean
    public Binding ledgerCheckoutBinding() {
        return BindingBuilder.bind(ledgerQueue()).to(hotelExchange())
                .with("hotel.ledger.checkout");
    }

    @Bean
    public Binding auditBinding() {
        return BindingBuilder.bind(auditQueue()).to(hotelExchange())
                .with("hotel.audit.*");
    }

    // ==================== MessageConverter (JSON) ====================
    @Bean
    public MessageConverter messageConverter() {
        return new Jackson2JsonMessageConverter();
    }

    // ==================== RabbitTemplate ====================
    @Bean
    public RabbitTemplate rabbitTemplate(ConnectionFactory factory,
                                          MessageConverter converter) {
        RabbitTemplate template = new RabbitTemplate(factory);
        template.setMessageConverter(converter);

        // 投递确认回调
        template.setConfirmCallback((correlationData, ack, cause) -> {
            if (!ack) {
                log.warn("消息投递失败: {}, 原因: {}",
                    correlationData != null ? correlationData.getId() : "unknown", cause);
            }
        });

        // 不可路由消息回调
        template.setReturnsCallback(returned -> {
            log.warn("消息无法路由: exchange={}, routingKey={}, replyText={}",
                returned.getExchange(), returned.getRoutingKey(), returned.getReplyText());
        });

        return template;
    }
}
