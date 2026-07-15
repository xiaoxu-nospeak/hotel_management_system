package com.hotel.management.repository;

import com.hotel.management.entity.CleaningTask;
import com.hotel.management.enums.CleaningTaskStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public interface CleaningTaskRepository extends JpaRepository<CleaningTask, Long> {

    List<CleaningTask> findByScheduledDate(LocalDate scheduledDate);

    List<CleaningTask> findByRoomId(Long roomId);

    List<CleaningTask> findByAssignedTo(String assignedTo);

    List<CleaningTask> findByStatus(CleaningTaskStatus status);

    List<CleaningTask> findByScheduledDateAndStatus(LocalDate scheduledDate, CleaningTaskStatus status);

    @Query("SELECT c.status, COUNT(c) FROM CleaningTask c WHERE c.scheduledDate = :date GROUP BY c.status")
    List<Object[]> countByStatusOnDate(@Param("date") LocalDate date);

    @Query("SELECT c.assignedTo, COUNT(c) FROM CleaningTask c WHERE c.scheduledDate = :date GROUP BY c.assignedTo")
    List<Object[]> countByAssigneeOnDate(@Param("date") LocalDate date);

    @Query("SELECT COUNT(c) FROM CleaningTask c WHERE c.scheduledDate = :date AND c.status = 'COMPLETED'")
    Long countCompletedOnDate(@Param("date") LocalDate date);

    @Query("SELECT COUNT(c) FROM CleaningTask c WHERE c.scheduledDate = :date")
    Long countTotalOnDate(@Param("date") LocalDate date);
}
