package com.smartparking.mapper;

import com.smartparking.dto.response.ParkingTicketResponse;
import com.smartparking.entity.ParkingTicket;
import org.mapstruct.Mapper;

import java.util.List;

@Mapper(componentModel = "spring")
public interface ParkingTicketMapper {

    ParkingTicketResponse toResponse(ParkingTicket ticket);

    List<ParkingTicketResponse> toResponseList(List<ParkingTicket> tickets);
}
