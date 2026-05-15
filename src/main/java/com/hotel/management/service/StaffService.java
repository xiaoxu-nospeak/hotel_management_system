package com.hotel.management.service;

import com.hotel.management.entity.Staff;
import com.hotel.management.enums.StaffStatus;
import com.hotel.management.repository.StaffRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class StaffService {

    private final StaffRepository staffRepository;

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
}
