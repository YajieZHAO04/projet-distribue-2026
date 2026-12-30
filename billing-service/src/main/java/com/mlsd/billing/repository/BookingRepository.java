package com.mlsd.billing.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.mlsd.billing.entity.Booking;

public interface BookingRepository extends JpaRepository<Booking, Long> {

    List<Booking> findAllByOrderByIdDesc();

    List<Booking> findByPlateNumberOrderByIdDesc(String plateNumber);

    List<Booking> findByStatusOrderByIdDesc(String status);

    Optional<Booking> findFirstByPlateNumberAndStatusOrderByIdDesc(String plateNumber, String status);
}
