package com.smartparking.repository;

import com.smartparking.entity.ParkingTicket;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ParkingTicketRepository extends JpaRepository<ParkingTicket, Long> {

    List<ParkingTicket> findByLicensePlateContainingIgnoreCase(String licensePlate);

    Page<ParkingTicket> findByLicensePlateIgnoreCaseOrderByEntryTimeDesc(String licensePlate, Pageable pageable);

    Optional<ParkingTicket> findByIdAndActiveTrue(Long id);
}
