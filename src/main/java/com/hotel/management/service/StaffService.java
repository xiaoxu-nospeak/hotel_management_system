package com.hotel.management.service;

import com.hotel.management.dto.StaffRequest;
import com.hotel.management.dto.StaffResponse;
import com.hotel.management.entity.Staff;
import com.hotel.management.enums.StaffStatus;
import com.hotel.management.repository.StaffRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class StaffService {

    private final StaffRepository staffRepository;
    private final PasswordEncoder passwordEncoder;

    public List<Staff> findAll() {
        return staffRepository.findAll();
    }

    public Staff findById(Long id) {
        return staffRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("员工不存在: " + id));
    }

    public Staff findByUsername(String username) {
        return staffRepository.findByUsername(username)
                .orElseThrow(() -> new EntityNotFoundException("员工不存在: " + username));
    }

    @Transactional
    public Staff create(Staff staff) {
        if (staffRepository.findByUsername(staff.getUsername()).isPresent()) {
            throw new IllegalArgumentException("用户名已存在");
        }
        return staffRepository.save(staff);
    }

    @Transactional
    public Staff update(Long id, Staff staffDetails) {
        Staff staff = findById(id);
        staff.setName(staffDetails.getName());
        staff.setRole(staffDetails.getRole());
        staff.setDepartment(staffDetails.getDepartment());
        staff.setPhone(staffDetails.getPhone());
        staff.setEmail(staffDetails.getEmail());
        return staffRepository.save(staff);
    }

    @Transactional
    public Staff updateStatus(Long id, StaffStatus status) {
        Staff staff = findById(id);
        staff.setStatus(status);
        return staffRepository.save(staff);
    }

    @Transactional
    public void delete(Long id) {
        staffRepository.deleteById(id);
    }

    // 【新增方法 1】从 DTO 创建员工
    @Transactional
    public StaffResponse createFromDTO(StaffRequest request) {
        if (staffRepository.findByUsername(request.getUsername()).isPresent()) {
            throw new IllegalStateException("用户名已存在: " + request.getUsername());
        }
        Staff staff = new Staff();
        staff.setUsername(request.getUsername());
        staff.setPassword(passwordEncoder.encode(request.getPassword()));  // ★ BCrypt 加密
        staff.setName(request.getName());
        staff.setRole(request.getRole());
        staff.setDepartment(request.getDepartment());
        staff.setPhone(request.getPhone());
        staff.setEmail(request.getEmail());
        staff.setStatus(StaffStatus.ACTIVE);
        return StaffResponse.fromEntity(staffRepository.save(staff));
    }

    // 【新增方法 2】从 DTO 更新员工
    @Transactional
    public StaffResponse updateFromDTO(Long id, StaffRequest request) {
        Staff staff = findById(id);
        staff.setName(request.getName());
        staff.setRole(request.getRole());
        staff.setDepartment(request.getDepartment());
        staff.setPhone(request.getPhone());
        staff.setEmail(request.getEmail());
        // 仅在密码非空时更新密码
        if (request.getPassword() != null && !request.getPassword().isBlank()) {
            staff.setPassword(passwordEncoder.encode(request.getPassword()));
        }
        return StaffResponse.fromEntity(staffRepository.save(staff));
    }

    // 【新增方法 3】查询并返回安全的 StaffResponse（不暴露密码）
    public List<StaffResponse> findAllAsResponse() {
        return staffRepository.findAll().stream()
                .map(StaffResponse::fromEntity)
                .toList();
    }

    // 【新增方法 4】
    public StaffResponse findByIdAsResponse(Long id) {
        return StaffResponse.fromEntity(findById(id));
    }

    @Transactional
    public StaffResponse updateStatusAsResponse(Long id, StaffStatus status){
        Staff staff = updateStatus(id,status);
        return StaffResponse.fromEntity(staff);
    }
}
