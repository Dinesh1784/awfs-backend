package com.awfs.backend.billing.service;

import com.awfs.backend.billing.domain.MembershipStatus;
import com.awfs.backend.billing.repository.MembershipRepository;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;

/** Marks memberships EXPIRED after their end date: at startup (PC may have been off) and every night. */
@Component
@RequiredArgsConstructor
public class MembershipExpiryJob {

    private static final Logger log = LoggerFactory.getLogger(MembershipExpiryJob.class);

    private final MembershipRepository membershipRepository;
    private final Clock clock;

    @EventListener(ApplicationReadyEvent.class)
    @Scheduled(cron = "0 5 0 * * *")
    @Transactional
    public void expire() {
        int n = membershipRepository.expire(LocalDate.now(clock), MembershipStatus.ACTIVE, MembershipStatus.EXPIRED);
        if (n > 0) {
            log.info("Marked {} membership(s) as expired", n);
        }
    }
}
