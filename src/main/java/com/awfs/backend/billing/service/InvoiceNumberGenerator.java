package com.awfs.backend.billing.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Instant;
import java.time.ZonedDateTime;

/** INV-YYYY-<epoch seconds>. Year from the local machine timezone. */
@Component
@RequiredArgsConstructor
public class InvoiceNumberGenerator {

    private final Clock clock;

    public String next() {
        Instant now = clock.instant();
        int year = ZonedDateTime.ofInstant(now, clock.getZone()).getYear();
        return "INV-" + year + "-" + now.getEpochSecond();
    }

    /** Sleeps until the next whole second so the next number differs. */
    public void waitForNextSecond() {
        long ms = 1000 - (clock.millis() % 1000) + 5;
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
