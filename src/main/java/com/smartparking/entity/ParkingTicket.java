package com.smartparking.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "parking_tickets")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ParkingTicket {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank
    private String licensePlate;

    private LocalDateTime entryTime;

    private LocalDateTime exitTime;

    private BigDecimal feeCharged;

    private String slotNumber;

    @Enumerated(EnumType.STRING)
    private SlotType slotType;

    @Column(nullable = false)
    private boolean active; // true while vehicle is still parked
}
