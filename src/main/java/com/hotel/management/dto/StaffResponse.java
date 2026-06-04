package com.hotel.management.dto;


import com.hotel.management.entity.Staff;
import com.hotel.management.enums.StaffStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class StaffResponse {
    private Long id;
    private String username;
    private String name;
    private String role;
    private String department;
    private String phone;
    private String email;
    private StaffStatus status;
    private LocalDateTime createdAt;

    /** 从 Entity 转换为安全的响应 DTO */
    public static StaffResponse fromEntity(Staff staff) {
        return StaffResponse.builder()
                .id(staff.getId())
                .username(staff.getUsername())
                .name(staff.getName())
                .role(staff.getRole())
                .department(staff.getDepartment())
                .phone(staff.getPhone())
                .email(staff.getEmail())
                .status(staff.getStatus())
                .createdAt(staff.getCreatedAt())
                .build();
    }

}
