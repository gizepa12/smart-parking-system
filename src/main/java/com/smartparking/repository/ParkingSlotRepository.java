package com.smartparking.repository;

import com.smartparking.entity.ParkingSlot;
import com.smartparking.entity.SlotType;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ParkingSlotRepository extends JpaRepository<ParkingSlot, Long> {

    List<ParkingSlot> findByIsOccupiedFalse();

    List<ParkingSlot> findByIsOccupiedFalseAndSlotType(SlotType slotType);

    Optional<ParkingSlot> findBySlotNumber(String slotNumber);

    // Pessimistic write lock so two concurrent requests can't grab the same slot.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from ParkingSlot s where s.id = :id")
    Optional<ParkingSlot> findByIdForUpdate(@Param("id") Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from ParkingSlot s where s.isOccupied = false and s.slotType = :slotType order by s.id asc")
    List<ParkingSlot> findAvailableForUpdate(@Param("slotType") SlotType slotType);
}
