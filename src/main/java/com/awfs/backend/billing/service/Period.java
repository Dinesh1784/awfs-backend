package com.awfs.backend.billing.service;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;

/** Inclusive date range. No dates = current month (local machine date); all = everything. */
public record Period(LocalDate from, LocalDate to) {

    static final LocalDate MIN = LocalDate.of(2000, 1, 1);
    static final LocalDate MAX = LocalDate.of(2999, 12, 31);

    public static Period of(LocalDate from, LocalDate to, boolean all, Clock clock) {
        if (all) {
            return new Period(MIN, MAX);
        }
        if (from == null && to == null) {
            LocalDate today = LocalDate.now(clock);
            return new Period(today.withDayOfMonth(1), today.withDayOfMonth(today.lengthOfMonth()));
        }
        LocalDate f = from != null ? from : MIN;
        LocalDate t = to != null ? to : MAX;
        if (t.isBefore(f)) {
            throw new com.awfs.backend.common.exception.BadRequestException("'to' date must be on or after 'from'");
        }
        return new Period(f, t);
    }

    LocalDateTime start() {
        return from.atStartOfDay();
    }

    LocalDateTime endExclusive() {
        return to.plusDays(1).atStartOfDay();
    }
}
