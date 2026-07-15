package com.hotel.management.entity;

import com.hotel.management.enums.CleaningTaskStatus;
import com.hotel.management.enums.CleaningTaskType;
import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "cleaning_tasks")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class CleaningTask {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "room_id", nullable = false)
    private Room room;

    @Column(name = "assigned_to", length = 50)
    private String assignedTo;

    @Enumerated(EnumType.STRING)
    @Column(name = "task_type", length = 20)
    private CleaningTaskType taskType = CleaningTaskType.ROUTINE;

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private CleaningTaskStatus status = CleaningTaskStatus.PENDING;

    @Column
    private Integer priority = 0;

    @Column(name = "started_at")
    private LocalDateTime startedAt;

    @Column(name = "completed_at")
    private LocalDateTime completedAt;

    @Column(name = "scheduled_date", nullable = false)
    private LocalDate scheduledDate;

    @Column(length = 200)
    private String remark;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
}
