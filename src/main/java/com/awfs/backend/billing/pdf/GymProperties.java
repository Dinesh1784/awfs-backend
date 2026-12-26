package com.awfs.backend.billing.pdf;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** Gym details shown on invoices; set in application.properties (awfs.gym.*). */
@ConfigurationProperties(prefix = "awfs.gym")
public record GymProperties(String name, String address, String phone, String gstin) {
}
