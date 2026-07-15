package com.hotel.management.mq.consumer;

import com.hotel.management.message.BaseMessage;
import com.hotel.management.message.ReservationEvent;
import com.rabbitmq.client.Channel;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.support.AmqpHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Component
@Slf4j
public class ReservationNotificationConsumer {

    @RabbitListener(queues = "hotel.reservation.queue")
    public void onReservationCreated(
            @Payload BaseMessage<ReservationEvent> message,
            Channel channel,
            @Header(AmqpHeaders.DELIVERY_TAG) long deliveryTag) {

        try {
            ReservationEvent event = message.getData();
            log.info("收到预订创建事件，预订ID: {}, 客人: {}",
                event.getReservationId(), event.getGuestName());

            // TODO: 调用短信/邮件发送服务
            // smsService.sendBookingConfirmation(event.getGuestPhone(), event);

            // 手动确认消息
            channel.basicAck(deliveryTag, false);
        } catch (Exception e) {
            log.error("处理预订通知消息失败: {}", e.getMessage());
            try {
                // 消费失败，requeue 重新投递
                channel.basicNack(deliveryTag, false, true);
            } catch (IOException ex) {
                log.error("消息确认失败", ex);
            }
        }
    }
}
