package com.hotel.management.repository;

import com.hotel.management.entity.ChannelStat;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface ChannelStatRepository extends JpaRepository<ChannelStat, Long> {

    List<ChannelStat> findByStatDate(LocalDate statDate);

    Optional<ChannelStat> findByStatDateAndChannel(LocalDate statDate, String channel);

    List<ChannelStat> findByStatDateBetweenOrderByStatDateAsc(LocalDate start, LocalDate end);

    @Query("SELECT c.channel, SUM(c.bookingCount), SUM(c.roomNights), SUM(c.revenue), SUM(c.cancelledCount) " +
           "FROM ChannelStat c WHERE c.statDate BETWEEN :start AND :end GROUP BY c.channel")
    List<Object[]> sumByChannelInRange(@Param("start") LocalDate start, @Param("end") LocalDate end);

    @Query("SELECT c FROM ChannelStat c WHERE c.statDate BETWEEN :start AND :end AND c.channel = :channel ORDER BY c.statDate")
    List<ChannelStat> findByChannelAndDateRange(@Param("channel") String channel, @Param("start") LocalDate start, @Param("end") LocalDate end);
}
