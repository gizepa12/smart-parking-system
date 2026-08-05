package com.smartparking.service;

import com.smartparking.entity.SlotType;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PricingServiceTest {

    private final PricingService pricingService = new PricingService();

    @Test
    void offPeakRegularSlot_oneHour_chargesBaseRate() {
        // 22:00 is off-peak; REGULAR base rate is 3.00/hr
        LocalDateTime entry = LocalDateTime.of(2026, 1, 1, 22, 0);
        LocalDateTime exit = LocalDateTime.of(2026, 1, 1, 23, 0);

        BigDecimal fee = pricingService.calculateFee(SlotType.REGULAR, entry, exit);

        assertEquals(new BigDecimal("3.00"), fee);
    }

    @Test
    void peakHourCompactSlot_appliesMultiplier() {
        // 10:00 is peak; COMPACT base rate is 2.00/hr * 1.5 multiplier
        LocalDateTime entry = LocalDateTime.of(2026, 1, 1, 10, 0);
        LocalDateTime exit = LocalDateTime.of(2026, 1, 1, 11, 0);

        BigDecimal fee = pricingService.calculateFee(SlotType.COMPACT, entry, exit);

        assertEquals(new BigDecimal("3.00"), fee);
    }

    @Test
    void partialHour_roundsUpToNextHour() {
        LocalDateTime entry = LocalDateTime.of(2026, 1, 1, 22, 0);
        LocalDateTime exit = LocalDateTime.of(2026, 1, 1, 22, 30); // 30 min -> billed as 1 hr

        BigDecimal fee = pricingService.calculateFee(SlotType.REGULAR, entry, exit);

        assertEquals(new BigDecimal("3.00"), fee);
    }

    @Test
    void twoAndHalfHours_billsThreeHours() {
        LocalDateTime entry = LocalDateTime.of(2026, 1, 1, 22, 0);
        LocalDateTime exit = LocalDateTime.of(2026, 1, 2, 0, 30); // 2.5 hrs -> billed as 3 hrs

        BigDecimal fee = pricingService.calculateFee(SlotType.REGULAR, entry, exit);

        assertEquals(new BigDecimal("9.00"), fee);
    }

    @Test
    void exitBeforeEntry_throws() {
        LocalDateTime entry = LocalDateTime.of(2026, 1, 1, 10, 0);
        LocalDateTime exit = LocalDateTime.of(2026, 1, 1, 9, 0);

        org.junit.jupiter.api.Assertions.assertThrows(IllegalArgumentException.class,
                () -> pricingService.calculateFee(SlotType.REGULAR, entry, exit));
    }
}
