package com.hotel.management.mq.consumer;

import com.hotel.management.entity.Room;
import com.hotel.management.message.BaseMessage;
import com.hotel.management.message.RoomStatusEvent;
import com.hotel.management.repository.RoomRepository;
import com.rabbitmq.client.Channel;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.support.AmqpHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

@Component
@Slf4j
@RequiredArgsConstructor
public class RoomStatusConsumer {

    private final RoomRepository roomRepository;

    @RabbitListener(queues = "hotel.room.queue")
    public void onRoomStatusChanged(
            @Payload BaseMessage<RoomStatusEvent> message,
            Channel channel,
            @Header(AmqpHeaders.DELIVERY_TAG) long deliveryTag) {

        try {
            RoomStatusEvent event = message.getData();
            Room room = roomRepository.findById(event.getRoomId())
                .orElseThrow(() -> new RuntimeException("房间不存在"));

            room.setStatus(event.getNewStatus());
            roomRepository.save(room);

            log.info("房间 {} 状态更新: {}",
                event.getRoomId(), event.getNewStatus());

            channel.basicAck(deliveryTag, false);
        } catch (Exception e) {
            log.error("处理房间状态变更失败", e);
            try {
                channel.basicNack(deliveryTag, false, true);
            } catch (Exception ex) {
                log.error("消息确认失败", ex);
            }
        }
    }
}
