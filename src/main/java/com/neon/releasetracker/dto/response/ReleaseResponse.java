package com.neon.releasetracker.dto.response;

import com.neon.releasetracker.domain.enums.ReleaseStatus;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public record ReleaseResponse(
    UUID id,
    String name,
    String description,
    ReleaseStatus status,
    LocalDate releaseDate,
    Instant createdAt,
    Instant lastUpdateAt
) {}