package com.hotel.management.service;

import com.hotel.management.dto.GuestRequest;
import com.hotel.management.entity.Guest;
import com.hotel.management.enums.MemberLevel;
import com.hotel.management.repository.GuestRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.*;

import static com.hotel.management.util.BigDecimalHelper.toBigDecimal;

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

    // === 客户分析 ===

    public List<Map<String, Object>> getLevelStats() {
        List<Object[]> rows = guestRepository.groupByMemberLevel();
        List<Map<String, Object>> result = new ArrayList<>();
        for (Object[] row : rows) {
            Map<String, Object> map = new LinkedHashMap<>();
            MemberLevel level = (MemberLevel) row[0];
            map.put("level", level.name());
            map.put("levelName", level.getLabel());
            map.put("count", ((Number) row[1]).longValue());
            map.put("avgSpent", toBigDecimal(row[2]));
            map.put("avgVisits", row[3] != null ? ((Number) row[3]).doubleValue() : 0.0);
            result.add(map);
        }
        return result;
    }

    public List<Map<String, Object>> getRegionStats() {
        List<Object[]> rows = guestRepository.groupBySourceRegion();
        List<Map<String, Object>> result = new ArrayList<>();
        for (Object[] row : rows) {
            Map<String, Object> map = new LinkedHashMap<>();
            map.put("region", row[0]);
            map.put("count", ((Number) row[1]).longValue());
            map.put("totalSpent", toBigDecimal(row[2]));
            result.add(map);
        }
        return result;
    }

    public List<Map<String, Object>> getPurposeStats() {
        List<Object[]> rows = guestRepository.groupByTravelPurpose();
        List<Map<String, Object>> result = new ArrayList<>();
        for (Object[] row : rows) {
            Map<String, Object> map = new LinkedHashMap<>();
            Object purpose = row[0];
            map.put("purpose", purpose != null ? purpose.toString() : "OTHER");
            map.put("purposeName", purpose != null ? mapPurposeLabel(purpose.toString()) : "其他");
            map.put("count", ((Number) row[1]).longValue());
            map.put("avgSpent", toBigDecimal(row[2]));
            result.add(map);
        }
        return result;
    }

    public List<Guest> getTopSpenders(int limit) {
        return guestRepository.findTopSpenders(PageRequest.of(0, limit));
    }

    private String mapPurposeLabel(String purpose) {
        return switch (purpose) {
            case "BUSINESS" -> "商务";
            case "TOURISM" -> "旅游";
            case "FAMILY" -> "家庭";
            case "COUPLE" -> "情侣";
            case "OTHER" -> "其他";
            default -> purpose;
        };
    }
}
