package com.smartparking.dto.response;

import com.smartparking.entity.SlotType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ParkingTicketResponse {
    private Long id;
    private String licensePlate;
    private LocalDateTime entryTime;
    private LocalDateTime exitTime;
    private BigDecimal feeCharged;
    private String slotNumber;
    private SlotType slotType;
    private boolean active;
}
