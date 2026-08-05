package com.smartparking.mapper;

import com.smartparking.dto.response.ParkingSlotResponse;
import com.smartparking.entity.ParkingSlot;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.List;

@Mapper(componentModel = "spring")
public interface ParkingSlotMapper {

    @Mapping(target = "occupied", source = "occupied")
    ParkingSlotResponse toResponse(ParkingSlot slot);

    List<ParkingSlotResponse> toResponseList(List<ParkingSlot> slots);
}
