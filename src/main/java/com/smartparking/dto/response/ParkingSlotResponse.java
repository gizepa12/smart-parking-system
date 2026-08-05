package com.smartparking.dto.response;

import com.smartparking.entity.SlotType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ParkingSlotResponse {
    private Long id;
    private String slotNumber;
    private SlotType slotType;
    private boolean occupied;
    private LocalDateTime reservedUntil;
}
