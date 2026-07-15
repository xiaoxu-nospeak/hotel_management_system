package com.hotel.management.repository;

import com.hotel.management.entity.MonthlyTarget;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.List;

@Repository
public interface MonthlyTargetRepository extends JpaRepository<MonthlyTarget, Long> {

    Optional<MonthlyTarget> findByTargetYearAndTargetMonth(Integer year, Integer month);

    List<MonthlyTarget> findByTargetYear(Integer year);
}
