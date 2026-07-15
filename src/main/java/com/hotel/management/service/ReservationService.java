package com.hotel.management.service;

import com.hotel.management.dto.PageResult;
import com.hotel.management.dto.ReservationRequest;
import com.hotel.management.entity.Guest;
import com.hotel.management.entity.Reservation;
import com.hotel.management.entity.Room;
import com.hotel.management.enums.BookingChannel;
import com.hotel.management.enums.ReservationStatus;
import com.hotel.management.enums.RoomStatus;
import com.hotel.management.enums.SourceType;
import com.hotel.management.message.BaseMessage;
import com.hotel.management.message.ReservationEvent;
import com.hotel.management.repository.ReservationRepository;
import com.hotel.management.repository.RoomRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;


import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ReservationService {

    private final ReservationRepository reservationRepository;
    private final RoomRepository roomRepository;
    private final GuestService guestService;
    private final RoomService roomService;
    private final RabbitTemplate rabbitTemplate;

    public List<Reservation> findAll() {
        return reservationRepository.findAll();
    }

    /**
     * 分页查询预订列表，支持状态筛选和关键词搜索
     * @param page    页码 (0-based)
     * @param size    每页大小
     * @param status  状态筛选 (可选)
     * @param keyword 关键词搜索 (可选, 匹配预订号/客户名/房间号)
     */
    public PageResult<Reservation> findPage(int page, int size, ReservationStatus status, String keyword) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<Reservation> result = reservationRepository.findByFilters(status, keyword, pageable);
        return PageResult.of(result);
    }

    public Reservation findById(Long id) {
        return reservationRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("预订不存在: " + id));
    }

    public List<Reservation> findByStatus(ReservationStatus status) {
        return reservationRepository.findByStatus(status);
    }

    public List<Reservation> findByGuestId(Long guestId) {
        return reservationRepository.findByGuestId(guestId);
    }

    public List<Reservation> findTodayCheckIns() {
        return reservationRepository.findByCheckInDate(LocalDate.now());
    }

    public List<Reservation> findTodayCheckOuts() {
        return reservationRepository.findCheckOutsOnDate(LocalDate.now());
    }

    public List<Reservation> findUpcoming() {
        return reservationRepository.findUpcomingConfirmed(LocalDate.now());
    }

    @Transactional
    public Reservation create(ReservationRequest request) {
        Guest guest = guestService.findById(request.getGuestId());
        Room room = roomService.findById(request.getRoomId());

        if (room.getStatus() != RoomStatus.AVAILABLE && room.getStatus() != RoomStatus.CLEANING) {
            throw new IllegalStateException("房间不可用，当前状态: " + room.getStatus().getLabel());
        }

        long nights = ChronoUnit.DAYS.between(request.getCheckInDate(), request.getCheckOutDate());
        if (nights <= 0) {
            throw new IllegalArgumentException("退房日期必须晚于入住日期");
        }

        BigDecimal amount = room.getPrice().multiply(BigDecimal.valueOf(nights));
        String bookingNo = "BK" + LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"))
                + UUID.randomUUID().toString().substring(0, 4).toUpperCase();

        Reservation reservation = new Reservation();
        reservation.setBookingNo(bookingNo);
        reservation.setGuest(guest);
        reservation.setRoom(room);
        reservation.setCheckInDate(request.getCheckInDate());
        reservation.setCheckOutDate(request.getCheckOutDate());
        reservation.setNights((int) nights);
        reservation.setAmount(amount);
        reservation.setStatus(ReservationStatus.CONFIRMED);
        reservation.setRemark(request.getRemark());

        // 设置渠道和客源类型
        if (request.getChannel() != null && !request.getChannel().isBlank()) {
            reservation.setChannel(BookingChannel.valueOf(request.getChannel()));
        }
        if (request.getSourceType() != null && !request.getSourceType().isBlank()) {
            reservation.setSourceType(SourceType.valueOf(request.getSourceType()));
        }

        room.setStatus(RoomStatus.OCCUPIED);
        roomRepository.save(room);

        Reservation saved = reservationRepository.save(reservation);

        // === 新增：异步发送预订通知消息 ===
        ReservationEvent event = buildReservationEvent(saved);
        BaseMessage<ReservationEvent> message =
            BaseMessage.of("hotel.reservation.created", event);

        rabbitTemplate.convertAndSend(
            "hotel.exchange",
            "hotel.reservation.created",
            message
        );

        return saved;
    }

    private ReservationEvent buildReservationEvent(Reservation reservation) {
        ReservationEvent event = new ReservationEvent();
        event.setReservationId(reservation.getId());
        event.setGuestId(reservation.getGuest().getId());
        event.setRoomId(reservation.getRoom().getId());
        event.setCheckIn(reservation.getCheckInDate());
        event.setCheckOut(reservation.getCheckOutDate());
        event.setAmount(reservation.getAmount());
        event.setGuestName(reservation.getGuest().getName());
        event.setGuestPhone(reservation.getGuest().getPhone());
        return event;
    }

    @Transactional
    public Reservation checkIn(Long id) {
        Reservation reservation = findById(id);
        if (reservation.getStatus() != ReservationStatus.CONFIRMED && reservation.getStatus() != ReservationStatus.PENDING) {
            throw new IllegalStateException("只有已确认或待确认的预订可以办理入住");
        }
        reservation.setStatus(ReservationStatus.CHECKED_IN);
        reservation.getRoom().setStatus(RoomStatus.OCCUPIED);
        return reservationRepository.save(reservation);
    }

    @Transactional
    public Reservation checkOut(Long id) {
        Reservation reservation = findById(id);
        if (reservation.getStatus() != ReservationStatus.CHECKED_IN) {
            throw new IllegalStateException("只有已入住的预订可以办理退房");
        }
        reservation.setStatus(ReservationStatus.CHECKED_OUT);
        reservation.getRoom().setStatus(RoomStatus.CLEANING);

        // 更新客户消费记录
        guestService.addSpent(reservation.getGuest().getId(), reservation.getAmount());

        return reservationRepository.save(reservation);
    }

    @Transactional
    public Reservation cancel(Long id) {
        Reservation reservation = findById(id);
        if (reservation.getStatus() == ReservationStatus.CHECKED_OUT) {
            throw new IllegalStateException("已退房的预订不能取消");
        }
        reservation.setStatus(ReservationStatus.CANCELLED);
        if (reservation.getRoom().getStatus() == RoomStatus.OCCUPIED) {
            reservation.getRoom().setStatus(RoomStatus.AVAILABLE);
        }
        return reservationRepository.save(reservation);
    }

    @Transactional
    public void delete(Long id) {
        reservationRepository.deleteById(id);
    }

    @Transactional
    public Reservation update(Long id, ReservationRequest request) {
        Reservation reservation = findById(id);

        // 如果换了房间
        if (!reservation.getRoom().getId().equals(request.getRoomId())) {
            Room newRoom = roomService.findById(request.getRoomId());

            // 如果已入住，处理房间状态
            if (reservation.getStatus() == ReservationStatus.CHECKED_IN) {
                reservation.getRoom().setStatus(RoomStatus.AVAILABLE);
                newRoom.setStatus(RoomStatus.OCCUPIED);
                roomRepository.save(reservation.getRoom());
                roomRepository.save(newRoom);
            }

            reservation.setRoom(newRoom);
        }

        reservation.setCheckInDate(request.getCheckInDate());
        reservation.setCheckOutDate(request.getCheckOutDate());

        // 重新计算天数
        long nights = ChronoUnit.DAYS.between(request.getCheckInDate(), request.getCheckOutDate());
        reservation.setNights((int) nights);

        // 更新金额
        if (request.getAmount() != null) {
            reservation.setAmount(request.getAmount());
        }

        reservation.setRemark(request.getRemark());

        // 更新渠道和客源类型
        if (request.getChannel() != null && !request.getChannel().isBlank()) {
            reservation.setChannel(BookingChannel.valueOf(request.getChannel()));
        }
        if (request.getSourceType() != null && !request.getSourceType().isBlank()) {
            reservation.setSourceType(SourceType.valueOf(request.getSourceType()));
        }

        return reservationRepository.save(reservation);
    }
}
