package com.hotel.management.service;

import com.hotel.management.dto.GuestRequest;
import com.hotel.management.entity.Guest;
import com.hotel.management.enums.MemberLevel;
import com.hotel.management.repository.GuestRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
@RequiredArgsConstructor
public class GuestService {

    private final GuestRepository guestRepository;

    public List<Guest> findAll() {
        return guestRepository.findAll();
    }

    public Guest findById(Long id) {
        return guestRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("客户不存在: " + id));
    }

    public Guest findByPhone(String phone) {
        return guestRepository.findByPhone(phone)
                .orElseThrow(() -> new EntityNotFoundException("客户不存在: " + phone));
    }

    public List<Guest> search(String keyword) {
        return guestRepository.searchByKeyword(keyword);
    }

    @Transactional
    public Guest create(GuestRequest request) {
        Guest guest = new Guest();
        guest.setName(request.getName());
        guest.setPhone(request.getPhone());
        guest.setEmail(request.getEmail());
        guest.setIdCard(request.getIdCard());
        guest.setMemberLevel(request.getMemberLevel());
        return guestRepository.save(guest);
    }

    @Transactional
    public Guest update(Long id, GuestRequest request) {
        Guest guest = findById(id);
        guest.setName(request.getName());
        guest.setPhone(request.getPhone());
        guest.setEmail(request.getEmail());
        guest.setIdCard(request.getIdCard());
        guest.setMemberLevel(request.getMemberLevel());
        return guestRepository.save(guest);
    }

    @Transactional
    public void delete(Long id) {
        guestRepository.deleteById(id);
    }

    @Transactional
    public void addSpent(Long id, BigDecimal amount) {
        Guest guest = findById(id);
        guest.setTotalSpent(guest.getTotalSpent().add(amount));
        guest.setTotalVisits(guest.getTotalVisits() + 1);
        guestRepository.save(guest);
    }
}
