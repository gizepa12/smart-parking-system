package com.smartparking.controller;

import com.smartparking.dto.request.ReservationRequest;
import com.smartparking.dto.request.VehicleEntryRequest;
import com.smartparking.dto.response.ParkingSlotResponse;
import com.smartparking.dto.response.ParkingTicketResponse;
import com.smartparking.dto.response.ReservationResponse;
import com.smartparking.entity.ParkingSlot;
import com.smartparking.repository.ParkingSlotRepository;
import com.smartparking.service.ParkingService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/parking")
@RequiredArgsConstructor
@Tag(name = "Parking", description = "Vehicle entry/exit, availability, reservations, search & history")
@SecurityRequirement(name = "bearerAuth")
public class ParkingController {

    private final ParkingService parkingService;
    private final ParkingSlotRepository slotRepository;

    @PostMapping("/entry")
    @PreAuthorize("hasAnyRole('ADMIN','USER')")
    public ResponseEntity<ParkingTicketResponse> vehicleEntry(@Valid @RequestBody VehicleEntryRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(parkingService.vehicleEntry(request));
    }

    @PostMapping("/exit/{ticketId}")
    @PreAuthorize("hasAnyRole('ADMIN','USER')")
    public ResponseEntity<ParkingTicketResponse> vehicleExit(@PathVariable Long ticketId) {
        return ResponseEntity.ok(parkingService.vehicleExit(ticketId));
    }

    @GetMapping("/available")
    public ResponseEntity<List<ParkingSlotResponse>> getAvailableSlots() {
        return ResponseEntity.ok(parkingService.getAvailableSlots());
    }

    @PostMapping("/reserve")
    @PreAuthorize("hasAnyRole('ADMIN','USER')")
    public ResponseEntity<ReservationResponse> reserve(@Valid @RequestBody ReservationRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(parkingService.reserveSlot(request));
    }

    @DeleteMapping("/reserve/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','USER')")
    public ResponseEntity<Void> cancelReservation(@PathVariable Long id) {
        parkingService.cancelReservation(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/search")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<ParkingTicketResponse>> search(@RequestParam String query) {
        return ResponseEntity.ok(parkingService.searchByLicensePlate(query));
    }

    @GetMapping("/history/{licensePlate}")
    @PreAuthorize("hasAnyRole('ADMIN','USER')")
    public ResponseEntity<Page<ParkingTicketResponse>> getHistory(
            @PathVariable String licensePlate,
            @PageableDefault(size = 10, sort = "entryTime") Pageable pageable) {
        return ResponseEntity.ok(parkingService.getHistory(licensePlate, pageable));
    }

    // --- Admin: slot management (create/list slots, update pricing lives in PricingService) ---

    @PostMapping("/slots")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ParkingSlot> createSlot(@Valid @RequestBody ParkingSlot slot) {
        slot.setId(null);
        slot.setOccupied(false);
        return ResponseEntity.status(HttpStatus.CREATED).body(slotRepository.save(slot));
    }

    @GetMapping("/slots")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<ParkingSlot>> listSlots() {
        return ResponseEntity.ok(slotRepository.findAll());
    }
}
