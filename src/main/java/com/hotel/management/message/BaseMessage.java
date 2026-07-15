package com.hotel.management.message;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class BaseMessage<T> {
    private String eventId;
    private String eventType;
    private String timestamp;
    private String source;
    private T data;

    public static <T> BaseMessage<T> of(String eventType, T data) {
        BaseMessage<T> msg = new BaseMessage<>();
        msg.setEventId(UUID.randomUUID().toString());
        msg.setEventType(eventType);
        msg.setTimestamp(Instant.now().toString());
        msg.setSource("hotel-management-system");
        msg.setData(data);
        return msg;
    }
}
