package com.awfs.backend.user.dto;

public record UserStatsResponse(long total, long members, long staff, long trainers, long inactive) {
}
