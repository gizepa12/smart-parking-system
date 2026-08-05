package com.smartparking.service;

import com.smartparking.dto.request.ReservationRequest;
import com.smartparking.dto.request.VehicleEntryRequest;
import com.smartparking.dto.response.ParkingSlotResponse;
import com.smartparking.dto.response.ParkingTicketResponse;
import com.smartparking.dto.response.ReservationResponse;
import com.smartparking.entity.ParkingSlot;
import com.smartparking.entity.ParkingTicket;
import com.smartparking.entity.SlotType;
import com.smartparking.exception.InvalidSlotException;
import com.smartparking.exception.ParkingFullException;
import com.smartparking.exception.ResourceNotFoundException;
import com.smartparking.mapper.ParkingSlotMapper;
import com.smartparking.mapper.ParkingTicketMapper;
import com.smartparking.repository.ParkingSlotRepository;
import com.smartparking.repository.ParkingTicketRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ParkingService {

    private final ParkingSlotRepository slotRepository;
    private final ParkingTicketRepository ticketRepository;
    private final PricingService pricingService;
    private final ParkingSlotMapper slotMapper;
    private final ParkingTicketMapper ticketMapper;

    /**
     * Vehicle entry. Uses a pessimistic write lock on the candidate slot rows so
     * two concurrent entries can't both grab the same last free slot — see the
     * write-up on optimistic vs pessimistic locking for the reasoning.
     */
    @Transactional
    @CacheEvict(cacheNames = "availableSlots", allEntries = true)
    public ParkingTicketResponse vehicleEntry(VehicleEntryRequest request) {
        List<ParkingSlot> candidates = slotRepository.findAvailableForUpdate(request.getSlotType());
        if (candidates.isEmpty()) {
            throw new ParkingFullException("No available " + request.getSlotType() + " slots");
        }

        ParkingSlot slot = candidates.get(0);
        LocalDateTime now = LocalDateTime.now();

        slot.setOccupied(true);
        slot.setOccupiedByLicensePlate(request.getLicensePlate());
        slot.setOccupiedAt(now);
        slot.setReservedUntil(null);
        slotRepository.save(slot);

        ParkingTicket ticket = ParkingTicket.builder()
                .licensePlate(request.getLicensePlate())
                .entryTime(now)
                .slotNumber(slot.getSlotNumber())
                .slotType(slot.getSlotType())
                .active(true)
                .build();

        return ticketMapper.toResponse(ticketRepository.save(ticket));
    }

    @Transactional
    @CacheEvict(cacheNames = "availableSlots", allEntries = true)
    public ParkingTicketResponse vehicleExit(Long ticketId) {
        ParkingTicket ticket = ticketRepository.findByIdAndActiveTrue(ticketId)
                .orElseThrow(() -> new ResourceNotFoundException("No active ticket found with id " + ticketId));

        LocalDateTime now = LocalDateTime.now();
        BigDecimal fee = pricingService.calculateFee(ticket.getSlotType(), ticket.getEntryTime(), now);

        ticket.setExitTime(now);
        ticket.setFeeCharged(fee);
        ticket.setActive(false);
        ticketRepository.save(ticket);

        slotRepository.findBySlotNumber(ticket.getSlotNumber()).ifPresent(slot -> {
            slot.setOccupied(false);
            slot.setOccupiedByLicensePlate(null);
            slot.setOccupiedAt(null);
            slotRepository.save(slot);
        });

        return ticketMapper.toResponse(ticket);
    }

    @Cacheable(cacheNames = "availableSlots")
    public List<ParkingSlotResponse> getAvailableSlots() {
        return slotMapper.toResponseList(slotRepository.findByIsOccupiedFalse());
    }

    @Transactional
    @CacheEvict(cacheNames = "availableSlots", allEntries = true)
    public ReservationResponse reserveSlot(ReservationRequest request) {
        List<ParkingSlot> candidates = slotRepository.findAvailableForUpdate(request.getSlotType());
        if (candidates.isEmpty()) {
            throw new ParkingFullException("No available " + request.getSlotType() + " slots to reserve");
        }

        ParkingSlot slot = candidates.get(0);
        slot.setReservedUntil(request.getReservedUntil());
        slot.setOccupiedByLicensePlate(request.getLicensePlate()); // reservation holder, not yet occupying
        slotRepository.save(slot);

        return ReservationResponse.builder()
                .slotId(slot.getId())
                .slotNumber(slot.getSlotNumber())
                .licensePlate(request.getLicensePlate())
                .reservedUntil(slot.getReservedUntil())
                .build();
    }

    @Transactional
    @CacheEvict(cacheNames = "availableSlots", allEntries = true)
    public void cancelReservation(Long slotId) {
        ParkingSlot slot = slotRepository.findById(slotId)
                .orElseThrow(() -> new ResourceNotFoundException("No slot found with id " + slotId));

        if (slot.isOccupied()) {
            throw new InvalidSlotException("Cannot cancel reservation: slot is currently occupied");
        }
        if (slot.getReservedUntil() == null) {
            throw new InvalidSlotException("Slot " + slot.getSlotNumber() + " has no active reservation");
        }

        slot.setReservedUntil(null);
        slot.setOccupiedByLicensePlate(null);
        slotRepository.save(slot);
    }

    public List<ParkingTicketResponse> searchByLicensePlate(String query) {
        return ticketMapper.toResponseList(
                ticketRepository.findByLicensePlateContainingIgnoreCase(query));
    }

    public Page<ParkingTicketResponse> getHistory(String licensePlate, Pageable pageable) {
        return ticketRepository.findByLicensePlateIgnoreCaseOrderByEntryTimeDesc(licensePlate, pageable)
                .map(ticketMapper::toResponse);
    }
}
