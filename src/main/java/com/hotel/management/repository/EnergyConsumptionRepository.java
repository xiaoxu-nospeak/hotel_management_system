package com.hotel.management.repository;

import com.hotel.management.entity.EnergyConsumption;
import com.hotel.management.enums.MeterType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Repository
public interface EnergyConsumptionRepository extends JpaRepository<EnergyConsumption, Long> {

    List<EnergyConsumption> findByReadingDateBetween(LocalDate start, LocalDate end);

    List<EnergyConsumption> findByRoomIdAndReadingDateBetween(Long roomId, LocalDate start, LocalDate end);

    @Query("SELECT e.meterType, SUM(e.consumptionValue), SUM(e.totalCost) " +
           "FROM EnergyConsumption e WHERE e.readingDate BETWEEN :start AND :end GROUP BY e.meterType")
    List<Object[]> sumByMeterTypeInRange(@Param("start") LocalDate start, @Param("end") LocalDate end);

    @Query("SELECT e.room.id, e.room.roomNumber, SUM(e.totalCost) " +
           "FROM EnergyConsumption e WHERE e.readingDate BETWEEN :start AND :end GROUP BY e.room.id, e.room.roomNumber ORDER BY SUM(e.totalCost) DESC")
    List<Object[]> sumCostByRoomInRange(@Param("start") LocalDate start, @Param("end") LocalDate end);

    @Query("SELECT FUNCTION('YEAR', e.readingDate) AS yr, FUNCTION('MONTH', e.readingDate) AS mo, " +
           "e.meterType, SUM(e.consumptionValue), SUM(e.totalCost) " +
           "FROM EnergyConsumption e WHERE e.readingDate BETWEEN :start AND :end " +
           "GROUP BY FUNCTION('YEAR', e.readingDate), FUNCTION('MONTH', e.readingDate), e.meterType " +
           "ORDER BY yr, mo, e.meterType")
    List<Object[]> monthlyTrendByType(@Param("start") LocalDate start, @Param("end") LocalDate end);
}
