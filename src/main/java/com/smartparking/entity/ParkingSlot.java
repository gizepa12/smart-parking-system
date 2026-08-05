package com.smartparking.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "parking_slots")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ParkingSlot {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank
    @Column(unique = true, nullable = false)
    private String slotNumber;

    @Enumerated(EnumType.STRING)
    private SlotType slotType;

    @Column(nullable = false)
    private boolean isOccupied;

    private String occupiedByLicensePlate;

    private LocalDateTime occupiedAt;

    private LocalDateTime reservedUntil;

    @Version
    private Long version; // optimistic locking to avoid double-booking under concurrency
}
