package com.hotel.management.config;

import com.hotel.management.entity.Staff;
import com.hotel.management.repository.StaffRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class PasswordMigrationRunner implements CommandLineRunner {
    private final StaffRepository staffRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) {
        List<Staff> allStaff = staffRepository.findAll();
        int migrated = 0;

        for (Staff staff : allStaff) {
            // BCrypt 哈希以 $2a$ 开头
            if (!staff.getPassword().startsWith("$2a$")) {
                staff.setPassword(passwordEncoder.encode(staff.getPassword()));
                staffRepository.save(staff);
                migrated++;
                log.info("已迁移员工密码: {}", staff.getUsername());
            }
        }

        log.info("密码迁移完成，共处理 {} 个员工账户", migrated);
    }

}
