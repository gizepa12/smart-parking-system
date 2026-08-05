package com.smartparking.dto.request;

import com.smartparking.entity.SlotType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class VehicleEntryRequest {

    @NotBlank(message = "licensePlate is required")
    private String licensePlate;

    @NotNull(message = "slotType is required")
    private SlotType slotType;
}
