package com.hotel.management.service;

import com.hotel.management.dto.RoomRequest;
import com.hotel.management.entity.Room;
import com.hotel.management.enums.RoomStatus;
import com.hotel.management.repository.RoomRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
@RequiredArgsConstructor
public class RoomService {

    private final RoomRepository roomRepository;

    public List<Room> findAll() {
        return roomRepository.findAllFromView();
    }

    public Room findById(Long id) {
        return roomRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("房间不存在: " + id));
    }

    public Room findByRoomNumber(String roomNumber) {
        return roomRepository.findByRoomNumber(roomNumber)
                .orElseThrow(() -> new EntityNotFoundException("房间不存在: " + roomNumber));
    }

    public List<Room> findByStatus(RoomStatus status) {
        return roomRepository.findByStatus(status);
    }

    public List<Room> findByType(String roomType) {
        return roomRepository.findByRoomType(roomType);
    }

    @Transactional
    public Room create(RoomRequest request) {
        if (roomRepository.findByRoomNumber(request.getRoomNumber()).isPresent()) {
            throw new IllegalArgumentException("房间号已存在: " + request.getRoomNumber());
        }
        Room room = new Room();
        room.setRoomNumber(request.getRoomNumber());
        room.setRoomType(request.getRoomType());
        room.setFloor(request.getFloor());
        room.setPrice(request.getPrice());
        room.setStatus(request.getStatus());
        room.setCapacity(request.getCapacity());
        room.setDescription(request.getDescription());
        return roomRepository.save(room);
    }

    @Transactional
    public Room update(Long id, RoomRequest request) {
        Room room = findById(id);
        room.setRoomType(request.getRoomType());
        room.setFloor(request.getFloor());
        room.setPrice(request.getPrice());
        room.setCapacity(request.getCapacity());
        room.setDescription(request.getDescription());
        return roomRepository.save(room);
    }

    @Transactional
    public Room updateStatus(Long id, RoomStatus status) {
        Room room = findById(id);
        room.setStatus(status);
        return roomRepository.save(room);
    }

    @Transactional
    public void delete(Long id) {
        roomRepository.deleteById(id);
    }

    public List<Object[]> getRoomStatusStats() {
        return roomRepository.countByStatus();
    }
}
