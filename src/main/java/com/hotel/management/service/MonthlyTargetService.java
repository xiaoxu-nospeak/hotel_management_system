package com.hotel.management.service;

import com.hotel.management.dto.MonthlyTargetRequest;
import com.hotel.management.entity.MonthlyTarget;
import com.hotel.management.repository.MonthlyTargetRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
@RequiredArgsConstructor
public class MonthlyTargetService {

    private final MonthlyTargetRepository monthlyTargetRepository;

    public List<MonthlyTarget> findByYear(int year) {
        return monthlyTargetRepository.findAll().stream()
                .filter(t -> t.getTargetYear() == year)
                .toList();
    }

    public MonthlyTarget findByYearMonth(int year, int month) {
        return monthlyTargetRepository.findByTargetYearAndTargetMonth(year, month)
                .orElseThrow(() -> new EntityNotFoundException(
                        String.format("目标不存在: %d年%d月", year, month)));
    }

    @Transactional
    public MonthlyTarget createOrUpdate(MonthlyTargetRequest request) {
        MonthlyTarget target = monthlyTargetRepository
                .findByTargetYearAndTargetMonth(request.getTargetYear(), request.getTargetMonth())
                .orElseGet(() -> {
                    MonthlyTarget t = new MonthlyTarget();
                    t.setTargetYear(request.getTargetYear());
                    t.setTargetMonth(request.getTargetMonth());
                    return t;
                });

        if (request.getRevenueTarget() != null) target.setRevenueTarget(request.getRevenueTarget());
        if (request.getOccupancyTarget() != null) target.setOccupancyTarget(request.getOccupancyTarget());
        if (request.getAdrTarget() != null) target.setAdrTarget(request.getAdrTarget());

        return monthlyTargetRepository.save(target);
    }

    @Transactional
    public MonthlyTarget update(Long id, MonthlyTargetRequest request) {
        MonthlyTarget target = monthlyTargetRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("目标不存在: " + id));
        if (request.getRevenueTarget() != null) target.setRevenueTarget(request.getRevenueTarget());
        if (request.getOccupancyTarget() != null) target.setOccupancyTarget(request.getOccupancyTarget());
        if (request.getAdrTarget() != null) target.setAdrTarget(request.getAdrTarget());
        return monthlyTargetRepository.save(target);
    }
}
