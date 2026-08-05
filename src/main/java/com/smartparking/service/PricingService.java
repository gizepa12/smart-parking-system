package com.smartparking.service;

import com.smartparking.entity.SlotType;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Map;

/**
 * Dynamic pricing: a base hourly rate per slot type, with a peak-hour
 * multiplier and partial-hour billing rounded up to the next hour.
 * Kept as a pure, stateless calculator so it's trivially unit-testable
 * and swappable (e.g. for surge pricing fed by demand signals later).
 */
@Service
public class PricingService {

    private static final Map<SlotType, BigDecimal> HOURLY_RATES = Map.of(
            SlotType.COMPACT, new BigDecimal("2.00"),
            SlotType.REGULAR, new BigDecimal("3.00"),
            SlotType.LARGE, new BigDecimal("5.00"),
            SlotType.ELECTRIC, new BigDecimal("4.00")
    );

    private static final BigDecimal PEAK_MULTIPLIER = new BigDecimal("1.5");
    private static final int PEAK_START_HOUR = 7;
    private static final int PEAK_END_HOUR = 19; // 7am - 7pm considered peak

    public BigDecimal calculateFee(SlotType slotType, LocalDateTime entryTime, LocalDateTime exitTime) {
        if (exitTime.isBefore(entryTime)) {
            throw new IllegalArgumentException("exitTime cannot be before entryTime");
        }

        long minutes = Duration.between(entryTime, exitTime).toMinutes();
        long billableHours = (minutes + 59) / 60; // round up any partial hour
        if (billableHours == 0) {
            billableHours = 1; // minimum one hour charge
        }

        BigDecimal rate = HOURLY_RATES.getOrDefault(slotType, new BigDecimal("3.00"));
        boolean isPeak = isPeakHour(entryTime);
        BigDecimal effectiveRate = isPeak ? rate.multiply(PEAK_MULTIPLIER) : rate;

        return effectiveRate.multiply(BigDecimal.valueOf(billableHours))
                .setScale(2, RoundingMode.HALF_UP);
    }

    private boolean isPeakHour(LocalDateTime entryTime) {
        int hour = entryTime.getHour();
        return hour >= PEAK_START_HOUR && hour < PEAK_END_HOUR;
    }
}
