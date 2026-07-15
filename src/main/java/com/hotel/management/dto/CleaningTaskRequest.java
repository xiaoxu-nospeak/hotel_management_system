package com.hotel.management.dto;

import lombok.Data;

import java.time.LocalDate;

@Data
public class CleaningTaskRequest {
    private Long roomId;
    private String assignedTo;
    private String taskType;     // ROUTINE / DEEP_CLEAN / CHECKOUT / EMERGENCY
    private Integer priority;
    private LocalDate scheduledDate;
    private String remark;
}
