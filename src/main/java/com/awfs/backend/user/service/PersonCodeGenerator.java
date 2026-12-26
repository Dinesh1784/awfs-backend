package com.awfs.backend.user.service;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Year;

/**
 * Issues the next person code. Year comes from the local machine timezone (computed in the app).
 * The upsert locks the year's row, so concurrent registrations never get the same number.
 */
@Component
@RequiredArgsConstructor
public class PersonCodeGenerator {

    private static final String NEXT_VALUE_SQL = """
            INSERT INTO person_code_sequence (year, last_value) VALUES (?, 1)
            ON CONFLICT (year) DO UPDATE SET last_value = person_code_sequence.last_value + 1
            RETURNING last_value
            """;

    private final JdbcTemplate jdbcTemplate;
    private final Clock clock;

    @Transactional(propagation = Propagation.MANDATORY)
    public String nextCode() {
        int year = Year.now(clock).getValue();
        Integer value = jdbcTemplate.queryForObject(NEXT_VALUE_SQL, Integer.class, (short) year);
        return PersonCodeFormat.format(year, value);
    }
}
