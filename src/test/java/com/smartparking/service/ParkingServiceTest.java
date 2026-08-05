package com.smartparking.service;

import com.smartparking.dto.request.VehicleEntryRequest;
import com.smartparking.dto.response.ParkingTicketResponse;
import com.smartparking.entity.ParkingSlot;
import com.smartparking.entity.ParkingTicket;
import com.smartparking.entity.SlotType;
import com.smartparking.exception.ParkingFullException;
import com.smartparking.exception.ResourceNotFoundException;
import com.smartparking.mapper.ParkingSlotMapper;
import com.smartparking.mapper.ParkingTicketMapper;
import com.smartparking.repository.ParkingSlotRepository;
import com.smartparking.repository.ParkingTicketRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ParkingServiceTest {

    @Mock private ParkingSlotRepository slotRepository;
    @Mock private ParkingTicketRepository ticketRepository;
    @Mock private PricingService pricingService;
    @Mock private ParkingSlotMapper slotMapper;
    @Mock private ParkingTicketMapper ticketMapper;

    @InjectMocks
    private ParkingService parkingService;

    private ParkingSlot slot;

    @BeforeEach
    void setUp() {
        slot = ParkingSlot.builder()
                .id(1L)
                .slotNumber("R-1")
                .slotType(SlotType.REGULAR)
                .isOccupied(false)
                .build();
    }

    @Test
    void vehicleEntry_assignsFirstAvailableSlot() {
        VehicleEntryRequest request = new VehicleEntryRequest();
        request.setLicensePlate("ABC123");
        request.setSlotType(SlotType.REGULAR);

        when(slotRepository.findAvailableForUpdate(SlotType.REGULAR)).thenReturn(List.of(slot));
        when(ticketRepository.save(any(ParkingTicket.class))).thenAnswer(inv -> {
            ParkingTicket t = inv.getArgument(0);
            t.setId(100L);
            return t;
        });
        when(ticketMapper.toResponse(any(ParkingTicket.class)))
                .thenReturn(ParkingTicketResponse.builder().id(100L).licensePlate("ABC123").build());

        ParkingTicketResponse response = parkingService.vehicleEntry(request);

        assertEquals(100L, response.getId());
        assertTrue(slot.isOccupied());
        assertEquals("ABC123", slot.getOccupiedByLicensePlate());
        verify(slotRepository).save(slot);
    }

    @Test
    void vehicleEntry_noAvailableSlots_throwsParkingFull() {
        VehicleEntryRequest request = new VehicleEntryRequest();
        request.setLicensePlate("XYZ999");
        request.setSlotType(SlotType.LARGE);

        when(slotRepository.findAvailableForUpdate(SlotType.LARGE)).thenReturn(List.of());

        assertThrows(ParkingFullException.class, () -> parkingService.vehicleEntry(request));
        verify(ticketRepository, never()).save(any());
    }

    @Test
    void vehicleExit_calculatesFeeAndFreesSlot() {
        ParkingTicket ticket = ParkingTicket.builder()
                .id(100L)
                .licensePlate("ABC123")
                .entryTime(LocalDateTime.now().minusHours(2))
                .slotNumber("R-1")
                .slotType(SlotType.REGULAR)
                .active(true)
                .build();

        slot.setOccupied(true);
        slot.setOccupiedByLicensePlate("ABC123");

        when(ticketRepository.findByIdAndActiveTrue(100L)).thenReturn(Optional.of(ticket));
        when(pricingService.calculateFee(eq(SlotType.REGULAR), any(), any())).thenReturn(new BigDecimal("6.00"));
        when(slotRepository.findBySlotNumber("R-1")).thenReturn(Optional.of(slot));
        when(ticketMapper.toResponse(any(ParkingTicket.class)))
                .thenReturn(ParkingTicketResponse.builder().id(100L).feeCharged(new BigDecimal("6.00")).build());

        ParkingTicketResponse response = parkingService.vehicleExit(100L);

        assertEquals(new BigDecimal("6.00"), response.getFeeCharged());
        assertFalse(slot.isOccupied());
        assertNull(slot.getOccupiedByLicensePlate());
        assertFalse(ticket.isActive());
    }

    @Test
    void vehicleExit_unknownTicket_throwsNotFound() {
        when(ticketRepository.findByIdAndActiveTrue(999L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> parkingService.vehicleExit(999L));
    }
}
