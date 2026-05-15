package com.hotel.management.repository;

import com.hotel.management.entity.Guest;
import com.hotel.management.enums.MemberLevel;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface GuestRepository extends JpaRepository<Guest, Long> {

    Optional<Guest> findByPhone(String phone);

    Optional<Guest> findByIdCard(String idCard);

    List<Guest> findByMemberLevel(MemberLevel memberLevel);

    @Query("SELECT g FROM Guest g WHERE g.name LIKE %:keyword% OR g.phone LIKE %:keyword%")
    List<Guest> searchByKeyword(@Param("keyword") String keyword);

    @Query("SELECT COUNT(g) FROM Guest g")
    Long countTotalGuests();
}