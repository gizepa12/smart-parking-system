package com.smartparking.config;

import com.smartparking.entity.AppUser;
import com.smartparking.entity.ParkingSlot;
import com.smartparking.entity.Role;
import com.smartparking.entity.SlotType;
import com.smartparking.repository.AppUserRepository;
import com.smartparking.repository.ParkingSlotRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Seeds a demo admin/user account and a handful of parking slots on first
 * startup so the API is exercisable immediately (H2/dev profile convenience).
 */
@Component
@RequiredArgsConstructor
public class DataSeeder implements CommandLineRunner {

    private final AppUserRepository userRepository;
    private final ParkingSlotRepository slotRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) {
        if (userRepository.count() == 0) {
            userRepository.save(AppUser.builder()
                    .username("admin")
                    .password(passwordEncoder.encode("admin123"))
                    .role(Role.ADMIN)
                    .build());

            userRepository.save(AppUser.builder()
                    .username("user")
                    .password(passwordEncoder.encode("user123"))
                    .role(Role.USER)
                    .build());
        }

        if (slotRepository.count() == 0) {
            for (int i = 1; i <= 5; i++) {
                slotRepository.save(ParkingSlot.builder()
                        .slotNumber("C-" + i).slotType(SlotType.COMPACT).isOccupied(false).build());
            }
            for (int i = 1; i <= 5; i++) {
                slotRepository.save(ParkingSlot.builder()
                        .slotNumber("R-" + i).slotType(SlotType.REGULAR).isOccupied(false).build());
            }
            for (int i = 1; i <= 3; i++) {
                slotRepository.save(ParkingSlot.builder()
                        .slotNumber("L-" + i).slotType(SlotType.LARGE).isOccupied(false).build());
            }
            for (int i = 1; i <= 2; i++) {
                slotRepository.save(ParkingSlot.builder()
                        .slotNumber("E-" + i).slotType(SlotType.ELECTRIC).isOccupied(false).build());
            }
        }
    }
}
