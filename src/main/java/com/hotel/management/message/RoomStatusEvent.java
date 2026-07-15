package com.hotel.management.message;

import com.hotel.management.enums.RoomStatus;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class RoomStatusEvent {
    private Long roomId;
    private String roomNumber;
    private RoomStatus newStatus;
}
