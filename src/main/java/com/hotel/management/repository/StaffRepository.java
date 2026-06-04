package com.hotel.management.repository;

import com.hotel.management.entity.Staff;
import com.hotel.management.enums.StaffStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface StaffRepository extends JpaRepository<Staff, Long> {

    Optional<Staff> findByUsername(String username);

    List<Staff> findByStatus(StaffStatus status);

    List<Staff> findByDepartment(String department);
}