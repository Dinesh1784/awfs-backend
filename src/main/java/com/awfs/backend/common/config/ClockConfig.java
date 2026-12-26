package com.awfs.backend.common.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

@Configuration
public class ClockConfig {

    /** Local machine timezone; decides the year in person codes and invoice numbers. */
    @Bean
    public Clock clock() {
        return Clock.systemDefaultZone();
    }
}
