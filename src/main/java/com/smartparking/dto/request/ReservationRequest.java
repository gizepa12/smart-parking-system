package com.smartparking.dto.request;

import com.smartparking.entity.SlotType;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class ReservationRequest {

    @NotBlank(message = "licensePlate is required")
    private String licensePlate;

    @NotNull(message = "slotType is required")
    private SlotType slotType;

    @NotNull(message = "reservedUntil is required")
    @Future(message = "reservedUntil must be in the future")
    private LocalDateTime reservedUntil;
}
